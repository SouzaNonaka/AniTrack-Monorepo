package com.example.anitrack.ranking.service;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.ranking.dto.EpisodeRankingItem;
import com.example.anitrack.ranking.dto.MediaRankingItem;
import com.example.anitrack.ranking.dto.MediaSummaryResponse;
import com.example.anitrack.review.repository.EpisodeReviewRepository;
import com.example.anitrack.review.repository.MediaReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RankingService {

    private final MediaReviewRepository mediaReviewRepository;
    private final EpisodeReviewRepository episodeReviewRepository;

    public List<MediaRankingItem> topMediaByType(MediaType mediaType, int limit) {
        return mediaReviewRepository.findTopByMediaType(mediaType, PageRequest.of(0, limit));
    }

    public MediaSummaryResponse mediaSummary(Long externalMediaId, MediaType mediaType) {
        return mediaReviewRepository.findSummary(externalMediaId, mediaType)
                .orElse(new MediaSummaryResponse(externalMediaId, mediaType, 0.0, 0L));
    }

    public List<EpisodeRankingItem> topEpisodes(Long externalMediaId, int limit) {
        return episodeReviewRepository.findTopEpisodesByMedia(externalMediaId, PageRequest.of(0, limit));
    }
}
