package com.example.anitrack.infrastructure.web.ratelimit;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class RedisRateLimitCounterStore implements RateLimitCounterStore {

    private final StringRedisTemplate redisTemplate;

    @Override
    public RateLimitDecision tryConsume(String clientKey, Duration window, int limit) {
        long nowMillis = System.currentTimeMillis();
        long windowMillis = Math.max(1000L, window.toMillis());
        long bucketStartMillis = nowMillis - (nowMillis % windowMillis);
        String key = clientKey + ":" + bucketStartMillis;

        ValueOperations<String, String> ops = redisTemplate.opsForValue();
        Long count = ops.increment(key);
        if (count == null) {
            return new RateLimitDecision(true, 0);
        }
        if (count == 1L) {
            redisTemplate.expire(key, windowMillis, TimeUnit.MILLISECONDS);
        }

        if (count <= limit) {
            return new RateLimitDecision(true, 0);
        }

        long retryAfterMillis = Math.max(0L, windowMillis - (nowMillis - bucketStartMillis));
        long retryAfterSeconds = Math.max(1L, (retryAfterMillis + 999L) / 1000L);
        return new RateLimitDecision(false, retryAfterSeconds);
    }
}
