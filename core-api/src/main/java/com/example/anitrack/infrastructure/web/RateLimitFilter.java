package com.example.anitrack.infrastructure.web;

import com.example.anitrack.common.error.ApiError;
import com.example.anitrack.common.model.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.anitrack.infrastructure.web.ratelimit.InMemoryRateLimitCounterStore;
import com.example.anitrack.infrastructure.web.ratelimit.RateLimitCounterStore;
import com.example.anitrack.infrastructure.web.ratelimit.RateLimitDecision;
import com.example.anitrack.infrastructure.web.ratelimit.RedisRateLimitCounterStore;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper;
    private final org.springframework.beans.factory.ObjectProvider<InMemoryRateLimitCounterStore> inMemoryCounterStoreProvider;
    private final org.springframework.beans.factory.ObjectProvider<RedisRateLimitCounterStore> redisCounterStoreProvider;
    private final InMemoryRateLimitCounterStore localInMemoryCounterStore = new InMemoryRateLimitCounterStore();

    @Value("${anitrack.rate-limit.auth.max-requests:20}")
    private int authMaxRequests;

    @Value("${anitrack.rate-limit.auth.window-seconds:60}")
    private long authWindowSeconds;

    @Value("${anitrack.rate-limit.media-search.max-requests:60}")
    private int mediaSearchMaxRequests;

    @Value("${anitrack.rate-limit.media-search.window-seconds:60}")
    private long mediaSearchWindowSeconds;

    @Value("${anitrack.rate-limit.trusted-proxies:127.0.0.1,::1}")
    private String trustedProxiesRaw;

    @Value("${anitrack.rate-limit.distributed.enabled:false}")
    private boolean distributedEnabled;

    @Value("${anitrack.rate-limit.distributed.key-prefix:anitrack:ratelimit}")
    private String distributedKeyPrefix;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Rule rule = resolveRule(request);
        if (rule == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = rule.keyPrefix + "|" + extractClientKey(rule, request);
        RateLimitDecision decision = selectedStore().tryConsume(clientKey, rule.window, rule.maxRequests);

        if (decision.allowed()) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
        log.warn(
                "Rate limit exceeded rule={} path={} method={} retryAfterSeconds={} clientKey={}",
                rule.keyPrefix,
                request.getRequestURI(),
                request.getMethod(),
                decision.retryAfterSeconds(),
                clientKey
        );
        ApiError body = ApiError.of(
                HttpStatus.TOO_MANY_REQUESTS.value(),
                ErrorCode.TOO_MANY_REQUESTS.name(),
                "Muitas requisicoes em pouco tempo. Tente novamente em instantes.",
                request.getRequestURI(),
                List.of(),
                correlationId(request)
        );
        objectMapper.writeValue(response.getOutputStream(), body);
    }

    private Rule resolveRule(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        if ("POST".equalsIgnoreCase(method) && path.startsWith("/api/v1/auth/")) {
            return new Rule("auth", Math.max(1, authMaxRequests), Duration.ofSeconds(Math.max(1, authWindowSeconds)), false);
        }
        if ("GET".equalsIgnoreCase(method) && "/api/v1/media/search".equals(path)) {
            return new Rule("media-search", Math.max(1, mediaSearchMaxRequests), Duration.ofSeconds(Math.max(1, mediaSearchWindowSeconds)), true);
        }
        return null;
    }

    private String extractClientKey(Rule rule, HttpServletRequest request) {
        if (rule.useAuthorizationFingerprint) {
            String auth = request.getHeader("Authorization");
            if (StringUtils.hasText(auth) && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
                String token = auth.substring(7).trim();
                if (StringUtils.hasText(token)) {
                    return "token:" + shortSha256(token);
                }
            }
        }

        String remoteAddr = request.getRemoteAddr();
        if (isTrustedProxy(remoteAddr)) {
            String forwardedFor = request.getHeader("X-Forwarded-For");
            if (StringUtils.hasText(forwardedFor)) {
                return forwardedFor.split(",")[0].trim();
            }
        }
        return StringUtils.hasText(remoteAddr) ? remoteAddr : "unknown";
    }

    private boolean isTrustedProxy(String remoteAddr) {
        if (!StringUtils.hasText(remoteAddr)) {
            return false;
        }
        return trustedProxies().contains(remoteAddr.trim());
    }

    private Set<String> trustedProxies() {
        if (!StringUtils.hasText(trustedProxiesRaw)) {
            return Set.of();
        }
        Set<String> values = new HashSet<>();
        Arrays.stream(trustedProxiesRaw.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .forEach(values::add);
        return values;
    }

    private String shortSha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(16);
            for (int i = 0; i < 8; i++) {
                builder.append(String.format("%02x", hash[i]));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException ex) {
            return Integer.toHexString(value.hashCode());
        }
    }

    private String correlationId(HttpServletRequest request) {
        Object attr = request.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTR);
        if (attr instanceof String value && !value.isBlank()) {
            return value;
        }
        String header = request.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);
        return (header == null || header.isBlank()) ? null : header;
    }

    private record Rule(String keyPrefix, int maxRequests, Duration window, boolean useAuthorizationFingerprint) {
    }

    private RateLimitCounterStore selectedStore() {
        if (!distributedEnabled) {
            return inMemoryStore();
        }

        RedisRateLimitCounterStore redisStore = redisCounterStoreProvider.getIfAvailable();
        if (redisStore == null) {
            return inMemoryStore();
        }
        return (clientKey, window, limit) -> {
            String key = distributedKeyPrefix + ":" + clientKey;
            try {
                return redisStore.tryConsume(key, window, limit);
            } catch (RuntimeException ex) {
                log.warn("event=rate_limit_redis_fallback reason={} key={}", ex.getMessage(), key);
                return inMemoryStore().tryConsume(clientKey, window, limit);
            }
        };
    }

    private InMemoryRateLimitCounterStore inMemoryStore() {
        InMemoryRateLimitCounterStore provided = inMemoryCounterStoreProvider.getIfAvailable();
        return provided != null ? provided : localInMemoryCounterStore;
    }
}
