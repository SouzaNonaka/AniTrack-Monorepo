package com.example.anitrack.follow.service;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.follow.dto.CreateFollowRequest;
import com.example.anitrack.follow.dto.FollowResponse;
import com.example.anitrack.follow.dto.UpdateFollowRequest;
import com.example.anitrack.follow.entity.FollowedMedia;
import com.example.anitrack.follow.repository.FollowedMediaRepository;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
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
public class FollowService {

    private final FollowedMediaRepository followedMediaRepository;
    private final UserRepository userRepository;

    @Transactional
    public FollowResponse follow(UUID userId, CreateFollowRequest request) {
        followedMediaRepository.findByUserIdAndExternalMediaIdAndMediaTypeAndActiveTrue(userId, request.externalMediaId(), request.mediaType())
                .ifPresent(it -> {
                    throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.CONFLICT, "Mídia já seguida ativamente");
                });

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Usuário não encontrado"));

        FollowedMedia entity = new FollowedMedia();
        entity.setId(UUID.randomUUID());
        entity.setUser(user);
        entity.setExternalMediaId(request.externalMediaId());
        entity.setMediaType(request.mediaType());
        entity.setFollowStatus(request.followStatus());
        entity.setActive(true);
        followedMediaRepository.save(entity);

        log.info(
                "event=follow_created userId={} followId={} externalMediaId={} mediaType={} followStatus={} correlationId={}",
                userId,
                entity.getId(),
                entity.getExternalMediaId(),
                entity.getMediaType(),
                entity.getFollowStatus(),
                correlationId()
        );
        return toResponse(entity);
    }

    @Transactional
    public FollowResponse updateStatus(UUID userId, UUID followId, UpdateFollowRequest request) {
        FollowedMedia entity = followedMediaRepository.findByUserIdAndId(userId, followId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Follow não encontrado"));
        entity.setFollowStatus(request.followStatus());

        log.info(
                "event=follow_status_updated userId={} followId={} externalMediaId={} mediaType={} followStatus={} correlationId={}",
                userId,
                entity.getId(),
                entity.getExternalMediaId(),
                entity.getMediaType(),
                entity.getFollowStatus(),
                correlationId()
        );
        return toResponse(entity);
    }

    @Transactional
    public void unfollow(UUID userId, UUID followId) {
        FollowedMedia entity = followedMediaRepository.findByUserIdAndId(userId, followId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Follow não encontrado"));
        entity.setActive(false);

        log.info(
                "event=follow_deactivated userId={} followId={} externalMediaId={} mediaType={} correlationId={}",
                userId,
                entity.getId(),
                entity.getExternalMediaId(),
                entity.getMediaType(),
                correlationId()
        );
    }

    public Page<FollowResponse> list(UUID userId, Pageable pageable) {
        return followedMediaRepository.findByUserIdAndActiveTrue(userId, pageable).map(this::toResponse);
    }

    private FollowResponse toResponse(FollowedMedia entity) {
        return new FollowResponse(entity.getId(), entity.getExternalMediaId(), entity.getMediaType(), entity.getFollowStatus(), entity.isActive());
    }

    private String correlationId() {
        return MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    }
}
