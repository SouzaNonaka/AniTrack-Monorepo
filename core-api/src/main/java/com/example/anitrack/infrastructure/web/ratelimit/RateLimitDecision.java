package com.example.anitrack.infrastructure.web.ratelimit;

public record RateLimitDecision(boolean allowed, long retryAfterSeconds) {
}
