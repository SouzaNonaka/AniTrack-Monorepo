package com.example.anitrack.follow.dto;

import com.example.anitrack.contracts.enums.FollowStatus;
import com.example.anitrack.contracts.enums.MediaType;
import jakarta.validation.constraints.NotNull;

public record CreateFollowRequest(
        @NotNull Long externalMediaId,
        @NotNull MediaType mediaType,
        @NotNull FollowStatus followStatus
) {
}
