package com.example.anitrack.notification.repository;

import com.example.anitrack.notification.entity.Notification;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    Page<Notification> findByUserId(UUID userId, Pageable pageable);
    Page<Notification> findByUserIdAndReadAtIsNull(UUID userId, Pageable pageable);
    Page<Notification> findByUserIdAndCreatedAtBetween(UUID userId, Instant from, Instant to, Pageable pageable);
    Page<Notification> findByUserIdAndReadAtIsNullAndCreatedAtBetween(UUID userId, Instant from, Instant to, Pageable pageable);
    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

    @Modifying
    @Query("update Notification n set n.readAt = :readAt where n.user.id = :userId and n.readAt is null")
    int markAllAsRead(@Param("userId") UUID userId, @Param("readAt") Instant readAt);
}
