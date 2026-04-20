package com.example.anitrack.service;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.notification.entity.Notification;
import com.example.anitrack.notification.repository.NotificationRepository;
import com.example.anitrack.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void shouldMarkOneAsRead() {
        UUID userId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();
        Notification n = new Notification();
        n.setId(notificationId);
        n.setReadAt(null);

        when(notificationRepository.findByIdAndUserId(notificationId, userId)).thenReturn(Optional.of(n));

        notificationService.markAsRead(userId, notificationId);

        assertNotNull(n.getReadAt());
    }

    @Test
    void shouldThrowNotFoundWhenNotificationMissing() {
        UUID userId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();

        when(notificationRepository.findByIdAndUserId(notificationId, userId)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> notificationService.markAsRead(userId, notificationId));
    }

    @Test
    void shouldMarkAllAsRead() {
        UUID userId = UUID.randomUUID();
        when(notificationRepository.markAllAsRead(eq(userId), any(Instant.class))).thenReturn(4);

        int updated = notificationService.markAllAsRead(userId);

        assertEquals(4, updated);
    }
}
