package com.example.anitrack.contracts.event;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.contracts.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record MediaUpdateEvent(
        UUID eventId,
        Instant occurredAt,
        Long externalMediaId,
        MediaType mediaType,
        NotificationType notificationType,
        Integer progressNumber,
        String titleSnapshot,
        Instant sourceUpdatedAt,
        Integer schemaVersion
) {
}
