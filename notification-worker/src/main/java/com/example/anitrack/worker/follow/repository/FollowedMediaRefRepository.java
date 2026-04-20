package com.example.anitrack.worker.follow.repository;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.worker.follow.entity.FollowedMediaRef;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FollowedMediaRefRepository extends JpaRepository<FollowedMediaRef, UUID> {
    List<FollowedMediaRef> findByExternalMediaIdAndMediaTypeAndActiveTrue(Long externalMediaId, MediaType mediaType);
}
