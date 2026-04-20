package com.example.anitrack.infrastructure.external.anilist;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

@Slf4j
@Component
public class AniListResiliencePolicy {

    private static final String METRIC_CIRCUIT_OPENED = "anitrack.anilist.circuit.opened.total";
    private static final String METRIC_FALLBACK = "anitrack.anilist.circuit.fallback.total";
    private static final String METRIC_REJECTED = "anitrack.anilist.circuit.rejected.total";

    private final int failureThreshold;
    private final Duration openDuration;
    private final MeterRegistry meterRegistry;

    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicLong openUntilEpochMillis = new AtomicLong(0);

    @Autowired
    public AniListResiliencePolicy(
            @Value("${anitrack.anilist.circuit.failure-threshold:3}") int failureThreshold,
            @Value("${anitrack.anilist.circuit.open-seconds:30}") long openSeconds,
            MeterRegistry meterRegistry
    ) {
        this.failureThreshold = Math.max(1, failureThreshold);
        this.openDuration = Duration.ofSeconds(Math.max(1, openSeconds));
        this.meterRegistry = meterRegistry;
    }

    AniListResiliencePolicy(int failureThreshold, long openSeconds) {
        this(failureThreshold, openSeconds, null);
    }

    public <T> T execute(String operation, Supplier<T> remoteCall, Supplier<T> fallbackWhenOpen) {
        long now = System.currentTimeMillis();
        if (isOpen(now)) {
            return onOpen(operation, fallbackWhenOpen);
        }

        try {
            T result = remoteCall.get();
            consecutiveFailures.set(0);
            return result;
        } catch (RuntimeException ex) {
            int failures = consecutiveFailures.incrementAndGet();
            if (failures >= failureThreshold) {
                long openUntil = System.currentTimeMillis() + openDuration.toMillis();
                openUntilEpochMillis.set(openUntil);
                consecutiveFailures.set(0);
                increment(METRIC_CIRCUIT_OPENED, operation);
                log.warn(
                        "Circuito da AniList aberto. operation={} threshold={} openForMs={}",
                        operation,
                        failureThreshold,
                        openDuration.toMillis()
                );
                return onOpen(operation, fallbackWhenOpen);
            }
            throw ex;
        }
    }

    private <T> T onOpen(String operation, Supplier<T> fallbackWhenOpen) {
        if (fallbackWhenOpen != null) {
            increment(METRIC_FALLBACK, operation);
            log.warn("Circuito da AniList aberto. Retornando fallback. operation={}", operation);
            return fallbackWhenOpen.get();
        }
        increment(METRIC_REJECTED, operation);
        throw new BusinessException(
                HttpStatus.SERVICE_UNAVAILABLE,
                ErrorCode.BUSINESS_RULE_VIOLATION,
                "AniList temporariamente indisponivel. Tente novamente em instantes."
        );
    }

    private boolean isOpen(long now) {
        return now < openUntilEpochMillis.get();
    }

    private void increment(String meterName, String operation) {
        if (meterRegistry != null) {
            meterRegistry.counter(meterName, "operation", operation).increment();
        }
    }
}
