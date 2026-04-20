package com.example.anitrack.infrastructure.web.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class InMemoryRateLimitCounterStore implements RateLimitCounterStore {

    private final Cache<String, FixedWindowCounter> counters = Caffeine.newBuilder()
            .maximumSize(20_000)
            .expireAfterAccess(Duration.ofMinutes(10))
            .build();

    @Override
    public RateLimitDecision tryConsume(String clientKey, Duration window, int limit) {
        FixedWindowCounter counter = counters.get(clientKey, key -> new FixedWindowCounter());
        return counter.tryConsume(System.currentTimeMillis(), window, limit);
    }

    private static class FixedWindowCounter {
        private long windowStartMillis;
        private int count;

        synchronized RateLimitDecision tryConsume(long nowMillis, Duration window, int limit) {
            long windowMillis = window.toMillis();
            if (windowStartMillis == 0L || (nowMillis - windowStartMillis) >= windowMillis) {
                windowStartMillis = nowMillis;
                count = 0;
            }

            count++;
            if (count <= limit) {
                return new RateLimitDecision(true, 0);
            }

            long retryAfterMillis = Math.max(0, windowMillis - (nowMillis - windowStartMillis));
            long retryAfterSeconds = Math.max(1, (retryAfterMillis + 999) / 1000);
            return new RateLimitDecision(false, retryAfterSeconds);
        }
    }
}
