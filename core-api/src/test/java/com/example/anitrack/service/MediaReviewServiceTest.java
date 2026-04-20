package com.example.anitrack.service;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.review.dto.CreateMediaReviewRequest;
import com.example.anitrack.review.dto.MediaReviewResponse;
import com.example.anitrack.review.repository.MediaReviewRepository;
import com.example.anitrack.review.service.MediaReviewService;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MediaReviewServiceTest {

    @Mock
    private MediaReviewRepository mediaReviewRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private MediaReviewService mediaReviewService;

    @Test
    void shouldThrowConflictWhenDuplicateReview() {
        UUID userId = UUID.randomUUID();
        CreateMediaReviewRequest request = new CreateMediaReviewRequest(20L, MediaType.ANIME, (short) 8, "ok", "text", false);

        when(mediaReviewRepository.findByUserIdAndExternalMediaIdAndMediaType(userId, 20L, MediaType.ANIME))
                .thenReturn(Optional.of(new com.example.anitrack.review.entity.MediaReview()));

        assertThrows(BusinessException.class, () -> mediaReviewService.create(userId, request));
    }

    @Test
    void shouldCreateMediaReview() {
        UUID userId = UUID.randomUUID();
        CreateMediaReviewRequest request = new CreateMediaReviewRequest(20L, MediaType.ANIME, (short) 9, "great", "text", false);

        User user = new User();
        user.setId(userId);

        when(mediaReviewRepository.findByUserIdAndExternalMediaIdAndMediaType(userId, 20L, MediaType.ANIME))
                .thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        MediaReviewResponse response = mediaReviewService.create(userId, request);

        assertEquals(userId, response.userId());
        assertEquals((short) 9, response.score());
    }
}
