package com.example.anitrack.episode.service;

import com.example.anitrack.episode.dto.EpisodeProgressResponse;
import com.example.anitrack.episode.dto.MarkEpisodeProgressRequest;
import com.example.anitrack.episode.entity.EpisodeProgress;
import com.example.anitrack.episode.repository.EpisodeProgressRepository;
import com.example.anitrack.user.entity.User;
import com.example.anitrack.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EpisodeProgressService {

    private final EpisodeProgressRepository episodeProgressRepository;
    private final UserRepository userRepository;

    @Transactional
    public void markWatched(UUID userId, MarkEpisodeProgressRequest request) {
        episodeProgressRepository
                .findByUserIdAndExternalMediaIdAndEpisodeNumber(userId, request.externalMediaId(), request.episodeNumber())
                .ifPresentOrElse(
                        existing -> { },
                        () -> {
                            User user = userRepository.findById(userId).orElseThrow();
                            EpisodeProgress entity = new EpisodeProgress();
                            entity.setId(UUID.randomUUID());
                            entity.setUser(user);
                            entity.setExternalMediaId(request.externalMediaId());
                            entity.setEpisodeNumber(request.episodeNumber());
                            entity.setWatchedAt(Instant.now());
                            episodeProgressRepository.save(entity);
                        }
                );
    }

    @Transactional
    public void unmarkWatched(UUID userId, Long externalMediaId, Integer episodeNumber) {
        episodeProgressRepository.deleteByUserIdAndExternalMediaIdAndEpisodeNumber(userId, externalMediaId, episodeNumber);
    }

    @Transactional(readOnly = true)
    public EpisodeProgressResponse listProgress(UUID userId, Long externalMediaId) {
        List<Integer> watched = episodeProgressRepository
                .findByUserIdAndExternalMediaIdOrderByEpisodeNumberAsc(userId, externalMediaId)
                .stream()
                .map(EpisodeProgress::getEpisodeNumber)
                .toList();
        return new EpisodeProgressResponse(externalMediaId, watched);
    }
}
