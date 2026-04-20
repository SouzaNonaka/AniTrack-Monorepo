package com.example.anitrack.episode.dto;

import jakarta.validation.constraints.NotNull;

public record MarkEpisodeProgressRequest(
        @NotNull Long externalMediaId,
        @NotNull Integer episodeNumber
) {
}
