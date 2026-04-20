package com.example.anitrack.review.dto;

import com.example.anitrack.contracts.enums.MediaType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateMediaReviewRequest(
        @NotNull Long externalMediaId,
        @NotNull MediaType mediaType,
        @NotNull @Min(1) @Max(10) Short score,
        String title,
        @NotBlank String content,
        boolean containsSpoiler
) {
}
