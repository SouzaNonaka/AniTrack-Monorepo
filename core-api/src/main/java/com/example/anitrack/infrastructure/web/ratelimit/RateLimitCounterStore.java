package com.example.anitrack.infrastructure.web.ratelimit;

import java.time.Duration;

public interface RateLimitCounterStore {

    RateLimitDecision tryConsume(String clientKey, Duration window, int limit);
}
