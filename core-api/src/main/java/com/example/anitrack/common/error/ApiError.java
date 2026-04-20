package com.example.anitrack.common.error;

import java.time.Instant;
import java.util.List;

public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        String correlationId,
        List<FieldErrorItem> fieldErrors
) {
    public static ApiError of(int status, String code, String message, String path, List<FieldErrorItem> fieldErrors) {
        return of(status, code, message, path, fieldErrors, null);
    }

    public static ApiError of(int status, String code, String message, String path, List<FieldErrorItem> fieldErrors, String correlationId) {
        return new ApiError(Instant.now(), status, code, message, path, correlationId, fieldErrors);
    }
}
