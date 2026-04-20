package com.example.anitrack.service;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.external.anilist.AniListClient;
import com.example.anitrack.infrastructure.external.anilist.dto.AniListMediaSnapshot;
import com.example.anitrack.review.dto.CreateEpisodeReviewRequest;
import com.example.anitrack.review.dto.EpisodeReviewResponse;
import com.example.anitrack.review.repository.EpisodeReviewRepository;
import com.example.anitrack.review.service.EpisodeReviewService;
import com.example.anitrack.user.entity.User;
import com.example.anitrack.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EpisodeReviewServiceTest {

    @Mock
    private EpisodeReviewRepository episodeReviewRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AniListClient aniListClient;

    @InjectMocks
    private EpisodeReviewService episodeReviewService;

    @Test
    void shouldValidateAnimeAndCreateEpisodeReview() {
        UUID userId = UUID.randomUUID();
        CreateEpisodeReviewRequest request = new CreateEpisodeReviewRequest(20L, 5, (short) 8, "good");
        User user = new User();
        user.setId(userId);

        when(aniListClient.fetchMedia(20L, MediaType.ANIME)).thenReturn(new AniListMediaSnapshot(20L, "Naruto", 220, null, null));
        when(episodeReviewRepository.findByUserIdAndExternalMediaIdAndEpisodeNumber(userId, 20L, 5)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        EpisodeReviewResponse response = episodeReviewService.create(userId, request);

        assertEquals(5, response.episodeNumber());
        verify(aniListClient).fetchMedia(20L, MediaType.ANIME);
    }

    @Test
    void shouldThrowConflictOnDuplicateEpisodeReview() {
        UUID userId = UUID.randomUUID();
        CreateEpisodeReviewRequest request = new CreateEpisodeReviewRequest(20L, 5, (short) 8, "good");

        when(aniListClient.fetchMedia(20L, MediaType.ANIME)).thenReturn(new AniListMediaSnapshot(20L, "Naruto", 220, null, null));
        when(episodeReviewRepository.findByUserIdAndExternalMediaIdAndEpisodeNumber(userId, 20L, 5))
                .thenReturn(Optional.of(new com.example.anitrack.review.entity.EpisodeReview()));

        assertThrows(BusinessException.class, () -> episodeReviewService.create(userId, request));
    }
}
