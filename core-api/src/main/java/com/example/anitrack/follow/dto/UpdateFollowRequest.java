package com.example.anitrack.follow.dto;

import com.example.anitrack.contracts.enums.FollowStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateFollowRequest(@NotNull FollowStatus followStatus) {
}
