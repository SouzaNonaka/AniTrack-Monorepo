package com.example.anitrack.notification.dto;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.contracts.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        Long externalMediaId,
        MediaType mediaType,
        NotificationType notificationType,
        Integer progressNumber,
        String message,
        Instant readAt,
        Instant createdAt
) {
}
