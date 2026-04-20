package com.example.anitrack.integration;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.review.entity.MediaReview;
import com.example.anitrack.review.repository.MediaReviewRepository;
import com.example.anitrack.user.entity.User;
import com.example.anitrack.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class ReviewQueryCountIntegrationTest {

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
        registry.add("spring.jpa.properties.hibernate.generate_statistics", () -> "true");
    }

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MediaReviewRepository mediaReviewRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void setup() {
        mediaReviewRepository.deleteAll();
        userRepository.deleteAll();

        List<User> users = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            User user = new User();
            user.setId(UUID.randomUUID());
            user.setEmail("reviewer" + i + "@example.com");
            user.setUsername("reviewer" + i);
            user.setPasswordHash("hash");
            user.setRoles("ROLE_USER");
            users.add(user);
        }
        userRepository.saveAll(users);

        short score = 5;
        for (User user : users) {
            MediaReview review = new MediaReview();
            review.setId(UUID.randomUUID());
            review.setUser(user);
            review.setExternalMediaId(20L);
            review.setMediaType(MediaType.ANIME);
            review.setScore(score++);
            review.setTitle("Title " + user.getUsername());
            review.setContent("Content " + user.getUsername());
            review.setContainsSpoiler(false);
            mediaReviewRepository.save(review);
        }
        mediaReviewRepository.flush();
        entityManager.clear();
    }

    @Test
    void shouldLoadReviewPageWithoutNPlusOneOnUserAssociation() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        Page<MediaReview> page = mediaReviewRepository.findByExternalMediaIdAndMediaType(
                20L,
                MediaType.ANIME,
                PageRequest.of(0, 5)
        );

        // Acessa o usuario de cada review para validar que nao existe consulta extra por item.
        page.getContent().forEach(r -> r.getUser().getUsername());

        long preparedStatements = statistics.getPrepareStatementCount();
        assertEquals(5, page.getContent().size());
        assertTrue(
                preparedStatements <= 3,
                "Expected bounded query count (content + count, optionally one extra), but got " + preparedStatements
        );
    }
}
