package com.example.anitrack.review.service;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
import com.example.anitrack.review.dto.CreateMediaReviewRequest;
import com.example.anitrack.review.dto.MediaReviewResponse;
import com.example.anitrack.review.dto.UpdateMediaReviewRequest;
import com.example.anitrack.review.entity.MediaReview;
import com.example.anitrack.review.repository.MediaReviewRepository;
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
public class MediaReviewService {

    private final MediaReviewRepository mediaReviewRepository;
    private final UserRepository userRepository;

    @Transactional
    public MediaReviewResponse create(UUID userId, CreateMediaReviewRequest request) {
        mediaReviewRepository.findByUserIdAndExternalMediaIdAndMediaType(userId, request.externalMediaId(), request.mediaType())
                .ifPresent(existing -> {
                    throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.CONFLICT, "Review de obra já existe");
                });

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Usuário não encontrado"));

        MediaReview entity = new MediaReview();
        entity.setId(UUID.randomUUID());
        entity.setUser(user);
        entity.setExternalMediaId(request.externalMediaId());
        entity.setMediaType(request.mediaType());
        entity.setScore(request.score());
        entity.setTitle(request.title());
        entity.setContent(request.content());
        entity.setContainsSpoiler(request.containsSpoiler());
        mediaReviewRepository.save(entity);

        log.info(
                "event=media_review_created userId={} reviewId={} externalMediaId={} mediaType={} correlationId={}",
                userId,
                entity.getId(),
                entity.getExternalMediaId(),
                entity.getMediaType(),
                correlationId()
        );
        return toResponse(entity);
    }

    @Transactional
    public MediaReviewResponse update(UUID userId, UUID reviewId, UpdateMediaReviewRequest request) {
        MediaReview entity = mediaReviewRepository.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Review não encontrada"));
        entity.setScore(request.score());
        entity.setTitle(request.title());
        entity.setContent(request.content());
        entity.setContainsSpoiler(request.containsSpoiler());

        log.info(
                "event=media_review_updated userId={} reviewId={} externalMediaId={} mediaType={} correlationId={}",
                userId,
                entity.getId(),
                entity.getExternalMediaId(),
                entity.getMediaType(),
                correlationId()
        );
        return toResponse(entity);
    }

    @Transactional
    public void delete(UUID userId, UUID reviewId) {
        MediaReview entity = mediaReviewRepository.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Review não encontrada"));
        mediaReviewRepository.delete(entity);

        log.info(
                "event=media_review_deleted userId={} reviewId={} externalMediaId={} mediaType={} correlationId={}",
                userId,
                entity.getId(),
                entity.getExternalMediaId(),
                entity.getMediaType(),
                correlationId()
        );
    }

    @Transactional(readOnly = true)
    public Page<MediaReviewResponse> listByMedia(Long externalMediaId, com.example.anitrack.contracts.enums.MediaType mediaType, Pageable pageable) {
        return mediaReviewRepository.findByExternalMediaIdAndMediaType(externalMediaId, mediaType, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<MediaReviewResponse> listByUser(UUID userId, Pageable pageable) {
        return mediaReviewRepository.findByUserId(userId, pageable).map(this::toResponse);
    }

    private MediaReviewResponse toResponse(MediaReview entity) {
        return new MediaReviewResponse(entity.getId(), entity.getUser().getId(), entity.getExternalMediaId(), entity.getMediaType(), entity.getScore(), entity.getTitle(), entity.getContent());
    }

    private String correlationId() {
        return MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    }
}
