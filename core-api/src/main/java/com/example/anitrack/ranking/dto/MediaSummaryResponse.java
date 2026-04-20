package com.example.anitrack.ranking.dto;

import com.example.anitrack.contracts.enums.MediaType;

public record MediaSummaryResponse(Long externalMediaId, MediaType mediaType, Double avgScore, Long totalReviews) {
}
