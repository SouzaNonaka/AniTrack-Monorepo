package com.example.anitrack.infrastructure.web.ratelimit;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisRateLimitCounterStoreTest {

    @Test
    void shouldSetExpiryWhenFirstIncrement() {
        StringRedisTemplate template = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(template.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L);

        RedisRateLimitCounterStore store = new RedisRateLimitCounterStore(template);
        RateLimitDecision decision = store.tryConsume("anitrack:ratelimit:auth|ip:1", Duration.ofSeconds(60), 2);

        assertTrue(decision.allowed());
        verify(template).expire(anyString(), eq(60_000L), eq(TimeUnit.MILLISECONDS));
    }

    @Test
    void shouldBlockWhenCounterExceedsLimit() {
        StringRedisTemplate template = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(template.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(3L);

        RedisRateLimitCounterStore store = new RedisRateLimitCounterStore(template);
        RateLimitDecision decision = store.tryConsume("anitrack:ratelimit:auth|ip:1", Duration.ofSeconds(60), 2);

        assertFalse(decision.allowed());
        assertTrue(decision.retryAfterSeconds() >= 1);
    }
}
