package com.example.anitrack.media.dto;

import com.example.anitrack.contracts.enums.MediaType;

public record MediaDetailsResponse(
        Long externalMediaId,
        MediaType mediaType,
        String title,
        Integer episodes,
        Integer chapters,
        Integer nextAiringEpisode
) {
}
