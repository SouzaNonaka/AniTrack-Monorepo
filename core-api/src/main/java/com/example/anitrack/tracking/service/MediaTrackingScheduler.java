package com.example.anitrack.tracking.service;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.contracts.enums.NotificationType;
import com.example.anitrack.contracts.event.MediaUpdateEvent;
import com.example.anitrack.follow.entity.FollowedMedia;
import com.example.anitrack.follow.repository.FollowedMediaRepository;
import com.example.anitrack.infrastructure.external.anilist.AniListClient;
import com.example.anitrack.infrastructure.external.anilist.dto.AniListMediaSnapshot;
import com.example.anitrack.infrastructure.messaging.MediaUpdatePublisher;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaTrackingScheduler {

    private final FollowedMediaRepository followedMediaRepository;
    private final AniListClient aniListClient;
    private final MediaUpdatePublisher mediaUpdatePublisher;
    private final MeterRegistry meterRegistry;

    @Scheduled(fixedDelayString = "${anitrack.tracking.poll-interval-ms:300000}")
    @Transactional
    public void pollAndPublishUpdates() {
        Timer.Sample sample = Timer.start(meterRegistry);
        int processed = 0;
        int published = 0;
        int page = 0;
        Page<FollowedMedia> batch;
        do {
            batch = followedMediaRepository.findByActiveTrue(PageRequest.of(page, 100));
            for (FollowedMedia follow : batch) {
                processed++;
                published += processFollow(follow);
            }
            page++;
        } while (batch.hasNext());

        meterRegistry.counter("anitrack.tracking.poll.executions").increment();
        meterRegistry.counter("anitrack.tracking.follows.processed").increment(processed);
        meterRegistry.counter("anitrack.tracking.events.published").increment(published);
        sample.stop(meterRegistry.timer("anitrack.tracking.poll.duration"));
    }

    private int processFollow(FollowedMedia follow) {
        try {
            AniListMediaSnapshot snapshot = aniListClient.fetchMedia(follow.getExternalMediaId(), follow.getMediaType());
            follow.setTitleSnapshot(snapshot.title());
            follow.setLastCheckedAt(Instant.now());

            if (follow.getMediaType() == MediaType.ANIME) {
                Integer latestEpisode = snapshot.episodes() != null ? snapshot.episodes()
                        : snapshot.nextAiringEpisode() != null ? snapshot.nextAiringEpisode() - 1 : null;
                if (latestEpisode != null) {
                    int previous = follow.getLastKnownEpisode() == null ? 0 : follow.getLastKnownEpisode();
                    int published = publishRange(follow, previous, latestEpisode, NotificationType.NEW_EPISODE);
                    follow.setLastKnownEpisode(Math.max(previous, latestEpisode));
                    return published;
                }
            } else {
                if (snapshot.chapters() != null) {
                    int previous = follow.getLastKnownChapter() == null ? 0 : follow.getLastKnownChapter();
                    int published = publishRange(follow, previous, snapshot.chapters(), NotificationType.NEW_CHAPTER);
                    follow.setLastKnownChapter(Math.max(previous, snapshot.chapters()));
                    return published;
                }
            }
            return 0;
        } catch (Exception ex) {
            log.warn("Tracking failure followId={} externalMediaId={} reason={}", follow.getId(), follow.getExternalMediaId(), ex.getMessage());
            meterRegistry.counter("anitrack.tracking.failures").increment();
            return 0;
        }
    }

    private int publishRange(FollowedMedia follow, int previous, int latest, NotificationType type) {
        if (latest <= previous) {
            return 0;
        }
        int published = 0;
        for (int n = previous + 1; n <= latest; n++) {
            MediaUpdateEvent event = new MediaUpdateEvent(
                    UUID.randomUUID(),
                    Instant.now(),
                    follow.getExternalMediaId(),
                    follow.getMediaType(),
                    type,
                    n,
                    follow.getTitleSnapshot(),
                    Instant.now(),
                    1
            );
            mediaUpdatePublisher.publish(event, routingKey(follow.getMediaType(), type));
            published++;
        }
        return published;
    }

    private String routingKey(MediaType mediaType, NotificationType type) {
        if (mediaType == MediaType.ANIME && type == NotificationType.NEW_EPISODE) {
            return "media.update.anime.episode";
        }
        return "media.update.manga.chapter";
    }
}
