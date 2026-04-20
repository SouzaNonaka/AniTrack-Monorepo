package com.example.anitrack.episode.dto;

import java.util.List;

public record EpisodeProgressResponse(Long externalMediaId, List<Integer> watchedEpisodes) {
}
