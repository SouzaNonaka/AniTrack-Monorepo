package com.example.anitrack.review.dto;

import com.example.anitrack.contracts.enums.MediaType;

import java.util.UUID;

public record MediaReviewResponse(UUID id, UUID userId, Long externalMediaId, MediaType mediaType, Short score, String title, String content) {
}
