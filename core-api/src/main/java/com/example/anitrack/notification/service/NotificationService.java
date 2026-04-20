package com.example.anitrack.notification.service;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
import com.example.anitrack.notification.dto.NotificationResponse;
import com.example.anitrack.notification.entity.Notification;
import com.example.anitrack.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public Page<NotificationResponse> list(UUID userId, boolean unreadOnly, Instant from, Instant to, Pageable pageable) {
        Pageable effectivePageable = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "createdAt"))
                : pageable;

        Instant start = from != null ? from : Instant.EPOCH;
        Instant end = to != null ? to : Instant.now().plus(3650, ChronoUnit.DAYS);

        log.debug(
                "event=notification_list_requested userId={} unreadOnly={} from={} to={} page={} size={} correlationId={}",
                userId,
                unreadOnly,
                start,
                end,
                effectivePageable.getPageNumber(),
                effectivePageable.getPageSize(),
                correlationId()
        );

        return unreadOnly
                ? notificationRepository.findByUserIdAndReadAtIsNullAndCreatedAtBetween(userId, start, end, effectivePageable).map(this::toResponse)
                : notificationRepository.findByUserIdAndCreatedAtBetween(userId, start, end, effectivePageable).map(this::toResponse);
    }

    @Transactional
    public void markAsRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Notificação não encontrada"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
            log.info(
                    "event=notification_marked_as_read userId={} notificationId={} correlationId={}",
                    userId,
                    notificationId,
                    correlationId()
            );
            return;
        }

        log.debug(
                "event=notification_mark_as_read_noop userId={} notificationId={} correlationId={}",
                userId,
                notificationId,
                correlationId()
        );
    }

    @Transactional
    public int markAllAsRead(UUID userId) {
        int updatedCount = notificationRepository.markAllAsRead(userId, Instant.now());
        log.info(
                "event=notifications_mark_all_as_read userId={} updatedCount={} correlationId={}",
                userId,
                updatedCount,
                correlationId()
        );
        return updatedCount;
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getExternalMediaId(),
                n.getMediaType(),
                n.getNotificationType(),
                n.getProgressNumber(),
                n.getMessage(),
                n.getReadAt(),
                n.getCreatedAt()
        );
    }

    private String correlationId() {
        return MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    }
}
