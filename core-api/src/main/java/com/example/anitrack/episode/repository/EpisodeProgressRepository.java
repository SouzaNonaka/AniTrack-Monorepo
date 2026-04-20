package com.example.anitrack.episode.repository;

import com.example.anitrack.episode.entity.EpisodeProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EpisodeProgressRepository extends JpaRepository<EpisodeProgress, UUID> {
    Optional<EpisodeProgress> findByUserIdAndExternalMediaIdAndEpisodeNumber(UUID userId, Long externalMediaId, Integer episodeNumber);
    List<EpisodeProgress> findByUserIdAndExternalMediaIdOrderByEpisodeNumberAsc(UUID userId, Long externalMediaId);
    void deleteByUserIdAndExternalMediaIdAndEpisodeNumber(UUID userId, Long externalMediaId, Integer episodeNumber);
}
