package com.example.anitrack.web;

import com.example.anitrack.auth.controller.AuthController;
import com.example.anitrack.auth.dto.AuthResponse;
import com.example.anitrack.auth.service.AuthService;
import com.example.anitrack.infrastructure.security.JwtAuthenticationFilter;
import com.example.anitrack.infrastructure.security.JwtTokenProvider;
import com.example.anitrack.infrastructure.security.RestAccessDeniedHandler;
import com.example.anitrack.infrastructure.security.RestAuthenticationEntryPoint;
import com.example.anitrack.infrastructure.security.SecurityConfig;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
import com.example.anitrack.infrastructure.web.RateLimitFilter;
import com.example.anitrack.infrastructure.web.ratelimit.RedisRateLimitCounterStore;
import com.example.anitrack.media.controller.MediaController;
import com.example.anitrack.media.service.MediaCatalogService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, MediaController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        CorrelationIdFilter.class,
        RateLimitFilter.class
})
@TestPropertySource(properties = {
        "anitrack.rate-limit.auth.max-requests=2",
        "anitrack.rate-limit.auth.window-seconds=60",
        "anitrack.rate-limit.media-search.max-requests=2",
        "anitrack.rate-limit.media-search.window-seconds=60",
        "anitrack.rate-limit.trusted-proxies=127.0.0.1,::1",
        "anitrack.rate-limit.distributed.enabled=true"
})
class RateLimitFilterDistributedModeTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private AuthService authService;

    @MockBean
    private MediaCatalogService mediaCatalogService;

    @MockBean
    private RedisRateLimitCounterStore redisRateLimitCounterStore;

    @Test
    void shouldUseRedisStoreWhenDistributedModeIsEnabled() throws Exception {
        UUID userId = UUID.randomUUID();
        when(authService.login(ArgumentMatchers.any())).thenReturn(new AuthResponse("token", userId, "user@example.com", "user"));
        when(redisRateLimitCounterStore.tryConsume(anyString(), eq(Duration.ofSeconds(60)), anyInt()))
                .thenReturn(new com.example.anitrack.infrastructure.web.ratelimit.RateLimitDecision(true, 0));

        String payload = """
                {
                  "email": "user@example.com",
                  "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.10")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isOk());

        verify(redisRateLimitCounterStore).tryConsume(anyString(), eq(Duration.ofSeconds(60)), eq(2));
    }

    @Test
    void shouldFallbackToInMemoryWhenRedisStoreFails() throws Exception {
        UUID userId = UUID.randomUUID();
        when(authService.login(ArgumentMatchers.any())).thenReturn(new AuthResponse("token", userId, "user@example.com", "user"));
        doThrow(new RuntimeException("redis unavailable"))
                .when(redisRateLimitCounterStore)
                .tryConsume(anyString(), eq(Duration.ofSeconds(60)), eq(2));

        String payload = """
                {
                  "email": "user@example.com",
                  "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.10")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.10")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.10")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isTooManyRequests());
    }
}
