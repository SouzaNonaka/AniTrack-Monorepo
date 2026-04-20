package com.example.anitrack.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateEpisodeReviewRequest(
        @NotNull Long externalMediaId,
        @NotNull Integer episodeNumber,
        @NotNull @Min(1) @Max(10) Short score,
        @NotBlank String content
) {
}
