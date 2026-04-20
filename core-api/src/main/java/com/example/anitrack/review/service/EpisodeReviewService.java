package com.example.anitrack.review.service;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.external.anilist.AniListClient;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
import com.example.anitrack.review.dto.CreateEpisodeReviewRequest;
import com.example.anitrack.review.dto.EpisodeReviewResponse;
import com.example.anitrack.review.dto.UpdateEpisodeReviewRequest;
import com.example.anitrack.review.entity.EpisodeReview;
import com.example.anitrack.review.repository.EpisodeReviewRepository;
import com.example.anitrack.user.entity.User;
import com.example.anitrack.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EpisodeReviewService {

    private final EpisodeReviewRepository episodeReviewRepository;
    private final UserRepository userRepository;
    private final AniListClient aniListClient;

    @Transactional
    public EpisodeReviewResponse create(UUID userId, CreateEpisodeReviewRequest request) {
        validateAnimeMedia(request.externalMediaId());
        episodeReviewRepository.findByUserIdAndExternalMediaIdAndEpisodeNumber(userId, request.externalMediaId(), request.episodeNumber())
                .ifPresent(existing -> {
                    throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.CONFLICT, "Review de episódio já existe");
                });

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Usuário não encontrado"));

        EpisodeReview entity = new EpisodeReview();
        entity.setId(UUID.randomUUID());
        entity.setUser(user);
        entity.setExternalMediaId(request.externalMediaId());
        entity.setEpisodeNumber(request.episodeNumber());
        entity.setScore(request.score());
        entity.setContent(request.content());
        episodeReviewRepository.save(entity);

        log.info(
                "event=episode_review_created userId={} reviewId={} externalMediaId={} episodeNumber={} correlationId={}",
                userId,
                entity.getId(),
                entity.getExternalMediaId(),
                entity.getEpisodeNumber(),
                correlationId()
        );
        return toResponse(entity);
    }

    @Transactional
    public EpisodeReviewResponse update(UUID userId, UUID reviewId, UpdateEpisodeReviewRequest request) {
        EpisodeReview entity = episodeReviewRepository.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Review de episódio não encontrada"));
        entity.setScore(request.score());
        entity.setContent(request.content());

        log.info(
                "event=episode_review_updated userId={} reviewId={} externalMediaId={} episodeNumber={} correlationId={}",
                userId,
                entity.getId(),
                entity.getExternalMediaId(),
                entity.getEpisodeNumber(),
                correlationId()
        );
        return toResponse(entity);
    }

    @Transactional
    public void delete(UUID userId, UUID reviewId) {
        EpisodeReview entity = episodeReviewRepository.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Review de episódio não encontrada"));
        episodeReviewRepository.delete(entity);

        log.info(
                "event=episode_review_deleted userId={} reviewId={} externalMediaId={} episodeNumber={} correlationId={}",
                userId,
                entity.getId(),
                entity.getExternalMediaId(),
                entity.getEpisodeNumber(),
                correlationId()
        );
    }

    @Transactional(readOnly = true)
    public Page<EpisodeReviewResponse> listByEpisode(Long externalMediaId, Integer episodeNumber, Pageable pageable) {
        return episodeReviewRepository.findByExternalMediaIdAndEpisodeNumber(externalMediaId, episodeNumber, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<EpisodeReviewResponse> listByUser(UUID userId, Pageable pageable) {
        return episodeReviewRepository.findByUserId(userId, pageable).map(this::toResponse);
    }

    private EpisodeReviewResponse toResponse(EpisodeReview entity) {
        return new EpisodeReviewResponse(entity.getId(), entity.getUser().getId(), entity.getExternalMediaId(), entity.getEpisodeNumber(), entity.getScore(), entity.getContent());
    }

    private void validateAnimeMedia(Long externalMediaId) {
        aniListClient.fetchMedia(externalMediaId, MediaType.ANIME);
    }

    private String correlationId() {
        return MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    }
}
