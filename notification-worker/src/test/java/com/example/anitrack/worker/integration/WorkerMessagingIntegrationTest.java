package com.example.anitrack.worker.integration;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.contracts.enums.NotificationType;
import com.example.anitrack.contracts.event.MediaUpdateEvent;
import com.example.anitrack.worker.follow.entity.FollowedMediaRef;
import com.example.anitrack.worker.follow.repository.FollowedMediaRefRepository;
import com.example.anitrack.worker.notification.repository.NotificationEntityRepository;
import com.example.anitrack.worker.repository.ProcessedEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class WorkerMessagingIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("anitrack")
            .withUsername("anitrack")
            .withPassword("anitrack");

    @Container
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3.13-management");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.flyway.enabled", () -> "false");

        registry.add("spring.rabbitmq.host", RABBIT::getHost);
        registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBIT::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBIT::getAdminPassword);
    }

    @Autowired
    private FollowedMediaRefRepository followedMediaRefRepository;

    @Autowired
    private NotificationEntityRepository notificationEntityRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void setup() {
        notificationEntityRepository.deleteAll();
        processedEventRepository.deleteAll();
        followedMediaRefRepository.deleteAll();

        FollowedMediaRef f1 = new FollowedMediaRef();
        f1.setId(UUID.randomUUID());
        f1.setUserId(UUID.randomUUID());
        f1.setExternalMediaId(20L);
        f1.setMediaType(MediaType.ANIME);
        f1.setActive(true);

        FollowedMediaRef f2 = new FollowedMediaRef();
        f2.setId(UUID.randomUUID());
        f2.setUserId(UUID.randomUUID());
        f2.setExternalMediaId(20L);
        f2.setMediaType(MediaType.ANIME);
        f2.setActive(true);

        followedMediaRefRepository.save(f1);
        followedMediaRefRepository.save(f2);
    }

    @Test
    void shouldFanOutAndAvoidDuplicates() throws Exception {
        MediaUpdateEvent event = new MediaUpdateEvent(
                UUID.randomUUID(),
                Instant.now(),
                20L,
                MediaType.ANIME,
                NotificationType.NEW_EPISODE,
                5,
                "Naruto",
                Instant.now(),
                1
        );

        rabbitTemplate.convertAndSend("anitrack.media.events", "media.update.anime.episode", event);
        awaitCount(2);

        // O mesmo eventId deve ser ignorado para garantir idempotencia no processamento.
        rabbitTemplate.convertAndSend("anitrack.media.events", "media.update.anime.episode", event);
        Thread.sleep(700);

        assertEquals(2L, notificationEntityRepository.count());
        assertEquals(1L, processedEventRepository.count());
    }

    private void awaitCount(long expected) throws Exception {
        long deadline = System.currentTimeMillis() + 8000;
        while (System.currentTimeMillis() < deadline) {
            if (notificationEntityRepository.count() == expected) {
                return;
            }
            Thread.sleep(200);
        }
        assertEquals(expected, notificationEntityRepository.count());
    }
}
