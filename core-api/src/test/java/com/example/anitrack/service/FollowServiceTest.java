package com.example.anitrack.service;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.contracts.enums.FollowStatus;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.follow.dto.CreateFollowRequest;
import com.example.anitrack.follow.dto.FollowResponse;
import com.example.anitrack.follow.entity.FollowedMedia;
import com.example.anitrack.follow.repository.FollowedMediaRepository;
import com.example.anitrack.follow.service.FollowService;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {

    @Mock
    private FollowedMediaRepository followedMediaRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private FollowService followService;

    @Test
    void shouldThrowConflictWhenAlreadyFollowing() {
        UUID userId = UUID.randomUUID();
        CreateFollowRequest request = new CreateFollowRequest(20L, MediaType.ANIME, FollowStatus.WATCHING);

        when(followedMediaRepository.findByUserIdAndExternalMediaIdAndMediaTypeAndActiveTrue(userId, 20L, MediaType.ANIME))
                .thenReturn(Optional.of(new FollowedMedia()));

        assertThrows(BusinessException.class, () -> followService.follow(userId, request));
    }

    @Test
    void shouldCreateFollow() {
        UUID userId = UUID.randomUUID();
        CreateFollowRequest request = new CreateFollowRequest(20L, MediaType.ANIME, FollowStatus.WATCHING);

        User user = new User();
        user.setId(userId);
        when(followedMediaRepository.findByUserIdAndExternalMediaIdAndMediaTypeAndActiveTrue(userId, 20L, MediaType.ANIME))
                .thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        FollowResponse response = followService.follow(userId, request);

        assertEquals(20L, response.externalMediaId());
        assertEquals(MediaType.ANIME, response.mediaType());
        assertTrue(response.active());
    }
}
