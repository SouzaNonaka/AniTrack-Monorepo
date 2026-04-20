package com.example.anitrack.infrastructure.external.anilist;

import com.example.anitrack.common.error.BusinessException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AniListResiliencePolicyTest {

    @Test
    void shouldOpenCircuitAfterThresholdAndUseFallbackWhenProvided() {
        AniListResiliencePolicy policy = new AniListResiliencePolicy(2, 30);
        AtomicInteger attempts = new AtomicInteger(0);

        assertThrows(RuntimeException.class, () ->
                policy.execute("searchMedia", () -> {
                    attempts.incrementAndGet();
                    throw new RuntimeException("boom-1");
                }, null)
        );

        String fallback = policy.execute("searchMedia", () -> {
            attempts.incrementAndGet();
            throw new RuntimeException("boom-2");
        }, () -> "fallback-value");

        assertEquals("fallback-value", fallback);

        String secondFallbackWhileOpen = policy.execute("searchMedia", () -> {
            attempts.incrementAndGet();
            return "should-not-run";
        }, () -> "fallback-value-2");

        assertEquals("fallback-value-2", secondFallbackWhileOpen);
        assertEquals(2, attempts.get());
    }

    @Test
    void shouldReturnServiceUnavailableWhenCircuitIsOpenWithoutFallback() {
        AniListResiliencePolicy policy = new AniListResiliencePolicy(1, 30);

        BusinessException opened = assertThrows(BusinessException.class, () ->
                policy.execute("fetchMedia", () -> {
                    throw new RuntimeException("boom");
                }, null)
        );
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, opened.getStatus());

        BusinessException stillOpen = assertThrows(BusinessException.class, () ->
                policy.execute("fetchMedia", () -> "should-not-run", null)
        );
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, stillOpen.getStatus());
    }

    @Test
    void shouldResetFailureCounterAfterSuccessfulCall() {
        AniListResiliencePolicy policy = new AniListResiliencePolicy(2, 30);

        assertThrows(RuntimeException.class, () ->
                policy.execute("searchMedia", () -> {
                    throw new RuntimeException("boom");
                }, null)
        );

        String success = policy.execute("searchMedia", () -> "ok", null);
        assertEquals("ok", success);

        assertThrows(RuntimeException.class, () ->
                policy.execute("searchMedia", () -> {
                    throw new RuntimeException("boom-again");
                }, null)
        );
    }

    @Test
    void shouldPublishCircuitMetrics() {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        AniListResiliencePolicy policy = new AniListResiliencePolicy(1, 30, meterRegistry);

        String fallback = policy.execute("searchMedia", () -> {
            throw new RuntimeException("boom");
        }, () -> "fallback");
        assertEquals("fallback", fallback);

        BusinessException rejected = assertThrows(BusinessException.class, () ->
                policy.execute("fetchMedia", () -> "should-not-run", null)
        );
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, rejected.getStatus());

        assertEquals(
                1.0,
                meterRegistry.get("anitrack.anilist.circuit.opened.total")
                        .tag("operation", "searchMedia")
                        .counter()
                        .count()
        );
        assertEquals(
                1.0,
                meterRegistry.get("anitrack.anilist.circuit.fallback.total")
                        .tag("operation", "searchMedia")
                        .counter()
                        .count()
        );
        assertEquals(
                1.0,
                meterRegistry.get("anitrack.anilist.circuit.rejected.total")
                        .tag("operation", "fetchMedia")
                        .counter()
                        .count()
        );
    }
}
