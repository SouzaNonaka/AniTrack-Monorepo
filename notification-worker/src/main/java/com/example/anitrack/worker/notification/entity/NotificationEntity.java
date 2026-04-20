package com.example.anitrack.worker.notification.entity;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.contracts.enums.NotificationType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
@Getter
@Setter
public class NotificationEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private Long externalMediaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MediaType mediaType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType notificationType;

    @Column(nullable = false)
    private Integer progressNumber;

    @Column(nullable = false, length = 500)
    private String message;

    private Instant readAt;

    @Column(nullable = false)
    private Instant createdAt;
}
