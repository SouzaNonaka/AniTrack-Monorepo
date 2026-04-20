package com.example.anitrack.follow.dto;

import com.example.anitrack.contracts.enums.FollowStatus;
import com.example.anitrack.contracts.enums.MediaType;

import java.util.UUID;

public record FollowResponse(
        UUID id,
        Long externalMediaId,
        MediaType mediaType,
        FollowStatus followStatus,
        boolean active
) {
}
