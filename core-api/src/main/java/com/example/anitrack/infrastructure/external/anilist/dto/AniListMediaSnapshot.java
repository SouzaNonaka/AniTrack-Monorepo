package com.example.anitrack.infrastructure.external.anilist.dto;

public record AniListMediaSnapshot(Long id, String title, Integer episodes, Integer chapters, Integer nextAiringEpisode) {
}
