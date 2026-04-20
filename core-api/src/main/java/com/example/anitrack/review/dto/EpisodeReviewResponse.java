package com.example.anitrack.review.dto;

import java.util.UUID;

public record EpisodeReviewResponse(UUID id, UUID userId, Long externalMediaId, Integer episodeNumber, Short score, String content) {
}
