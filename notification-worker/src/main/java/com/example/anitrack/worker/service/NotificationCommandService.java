package com.example.anitrack.worker.service;

import com.example.anitrack.contracts.event.MediaUpdateEvent;
import com.example.anitrack.contracts.enums.NotificationType;
import com.example.anitrack.worker.follow.entity.FollowedMediaRef;
import com.example.anitrack.worker.follow.repository.FollowedMediaRefRepository;
import com.example.anitrack.worker.notification.entity.NotificationEntity;
import com.example.anitrack.worker.notification.repository.NotificationEntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationCommandService {

    private final FollowedMediaRefRepository followedMediaRefRepository;
    private final NotificationEntityRepository notificationEntityRepository;

    @Transactional
    public void createNotificationsForEvent(MediaUpdateEvent event) {
        List<FollowedMediaRef> followers = followedMediaRefRepository.findByExternalMediaIdAndMediaTypeAndActiveTrue(
                event.externalMediaId(), event.mediaType()
        );

        int created = 0;
        int duplicates = 0;
        for (FollowedMediaRef follower : followers) {
            NotificationEntity notification = new NotificationEntity();
            notification.setId(UUID.randomUUID());
            notification.setUserId(follower.getUserId());
            notification.setExternalMediaId(event.externalMediaId());
            notification.setMediaType(event.mediaType());
            notification.setNotificationType(event.notificationType());
            notification.setProgressNumber(event.progressNumber());
            notification.setMessage(buildMessage(event));
            notification.setCreatedAt(Instant.now());
            try {
                notificationEntityRepository.save(notification);
                created++;
            } catch (DataIntegrityViolationException duplicate) {
                duplicates++;
                log.debug(
                        "event=worker_notification_duplicate_ignored eventId={} userId={} externalMediaId={} progressNumber={}",
                        event.eventId(),
                        follower.getUserId(),
                        event.externalMediaId(),
                        event.progressNumber()
                );
            }
        }
        log.info(
                "event=worker_notifications_fanned_out eventId={} externalMediaId={} mediaType={} followers={} created={} duplicates={}",
                event.eventId(),
                event.externalMediaId(),
                event.mediaType(),
                followers.size(),
                created,
                duplicates
        );
    }

    private String buildMessage(MediaUpdateEvent event) {
        String title = event.titleSnapshot() == null ? "mídia" : event.titleSnapshot();
        if (event.notificationType() == NotificationType.NEW_EPISODE) {
            return "Novo episódio " + event.progressNumber() + " disponível: " + title;
        }
        return "Novo capítulo " + event.progressNumber() + " disponível: " + title;
    }
}
