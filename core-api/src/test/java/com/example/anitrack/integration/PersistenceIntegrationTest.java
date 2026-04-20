package com.example.anitrack.integration;

import com.example.anitrack.contracts.enums.FollowStatus;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.follow.entity.FollowedMedia;
import com.example.anitrack.follow.repository.FollowedMediaRepository;
import com.example.anitrack.ranking.dto.MediaRankingItem;
import com.example.anitrack.review.entity.MediaReview;
import com.example.anitrack.review.repository.MediaReviewRepository;
import com.example.anitrack.user.entity.User;
import com.example.anitrack.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PersistenceIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("anitrack")
            .withUsername("anitrack")
            .withPassword("anitrack");

    @DynamicPropertySource
    static void dynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FollowedMediaRepository followedMediaRepository;

    @Autowired
    private MediaReviewRepository mediaReviewRepository;

    private UUID userId;

    @BeforeEach
    void setup() {
        mediaReviewRepository.deleteAll();
        followedMediaRepository.deleteAll();
        userRepository.deleteAll();

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("test@example.com");
        user.setUsername("tester");
        user.setPasswordHash("hash");
        user.setRoles("ROLE_USER");
        userRepository.save(user);
        userId = user.getId();
    }

    @Test
    void shouldEnforceUniqueActiveFollow() {
        User user = userRepository.findById(userId).orElseThrow();

        FollowedMedia one = new FollowedMedia();
        one.setId(UUID.randomUUID());
        one.setUser(user);
        one.setExternalMediaId(100L);
        one.setMediaType(MediaType.ANIME);
        one.setFollowStatus(FollowStatus.WATCHING);
        one.setActive(true);
        followedMediaRepository.saveAndFlush(one);

        FollowedMedia two = new FollowedMedia();
        two.setId(UUID.randomUUID());
        two.setUser(user);
        two.setExternalMediaId(100L);
        two.setMediaType(MediaType.ANIME);
        two.setFollowStatus(FollowStatus.WATCHING);
        two.setActive(true);

        assertThrows(DataIntegrityViolationException.class, () -> followedMediaRepository.saveAndFlush(two));
    }

    @Test
    void shouldReturnTopMediaRanking() {
        User user = userRepository.findById(userId).orElseThrow();

        MediaReview r1 = new MediaReview();
        r1.setId(UUID.randomUUID());
        r1.setUser(user);
        r1.setExternalMediaId(1L);
        r1.setMediaType(MediaType.ANIME);
        r1.setScore((short) 10);
        r1.setContent("great");
        mediaReviewRepository.save(r1);

        MediaReview r2 = new MediaReview();
        r2.setId(UUID.randomUUID());
        r2.setUser(user);
        r2.setExternalMediaId(2L);
        r2.setMediaType(MediaType.ANIME);
        r2.setScore((short) 7);
        r2.setContent("ok");
        mediaReviewRepository.save(r2);

        List<MediaRankingItem> top = mediaReviewRepository.findTopByMediaType(MediaType.ANIME, org.springframework.data.domain.PageRequest.of(0, 10));
        assertFalse(top.isEmpty());
        assertEquals(1L, top.getFirst().externalMediaId());
    }
}
