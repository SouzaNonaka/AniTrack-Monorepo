package com.example.anitrack.follow.repository;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.follow.entity.FollowedMedia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FollowedMediaRepository extends JpaRepository<FollowedMedia, UUID> {
    Optional<FollowedMedia> findByUserIdAndId(UUID userId, UUID id);
    Optional<FollowedMedia> findByUserIdAndExternalMediaIdAndMediaTypeAndActiveTrue(UUID userId, Long externalMediaId, MediaType mediaType);
    Page<FollowedMedia> findByUserIdAndActiveTrue(UUID userId, Pageable pageable);
    Page<FollowedMedia> findByActiveTrue(Pageable pageable);
}
