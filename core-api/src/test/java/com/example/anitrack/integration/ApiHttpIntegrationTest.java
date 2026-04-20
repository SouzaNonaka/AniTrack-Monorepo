package com.example.anitrack.integration;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.external.anilist.AniListClient;
import com.example.anitrack.infrastructure.external.anilist.dto.AniListMediaSnapshot;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ApiHttpIntegrationTest {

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
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private AniListClient aniListClient;

    @BeforeEach
    void setup() {
        jdbcTemplate.execute("TRUNCATE TABLE notifications, episode_progress, episode_reviews, media_reviews, followed_media, users, processed_events CASCADE");
        when(aniListClient.fetchMedia(anyLong(), eq(MediaType.ANIME)))
                .thenReturn(new AniListMediaSnapshot(20L, "Mock Anime", 24, null, null));
    }

    @Test
    void shouldRegisterLoginAndValidateJwtProtectedProfile() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        JsonNode registerBody = performRegister("user." + suffix + "@example.com", "user" + suffix, "password123");
        String loginToken = performLogin("user." + suffix + "@example.com", "password123").get("token").asText();

        mockMvc.perform(get("/api/v1/profile/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(loginToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(registerBody.get("userId").asText()))
                .andExpect(jsonPath("$.email").value(registerBody.get("email").asText()));

        int noTokenStatus = mockMvc.perform(get("/api/v1/profile/me"))
                .andReturn()
                .getResponse()
                .getStatus();
        assertEquals(401, noTokenStatus);

        int invalidTokenStatus = mockMvc.perform(get("/api/v1/profile/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer("token.invalido")))
                .andReturn()
                .getResponse()
                .getStatus();
        assertEquals(401, invalidTokenStatus);
    }

    @Test
    void shouldExecuteEpisodeProgressFlowMarkListDeleteList() throws Exception {
        String token = createUserAndLoginToken();

        mockMvc.perform(post("/api/v1/episodes/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"episodeNumber":3}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/episodes/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"episodeNumber":1}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/episodes/progress/20")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.externalMediaId").value(20))
                .andExpect(jsonPath("$.watchedEpisodes[0]").value(1))
                .andExpect(jsonPath("$.watchedEpisodes[1]").value(3));

        mockMvc.perform(delete("/api/v1/episodes/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"episodeNumber":1}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/episodes/progress/20")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.externalMediaId").value(20))
                .andExpect(jsonPath("$.watchedEpisodes.length()").value(1))
                .andExpect(jsonPath("$.watchedEpisodes[0]").value(3));

        mockMvc.perform(delete("/api/v1/episodes/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"episodeNumber":3}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/episodes/progress/20")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.externalMediaId").value(20))
                .andExpect(jsonPath("$.watchedEpisodes").isArray())
                .andExpect(jsonPath("$.watchedEpisodes.length()").value(0));

        mockMvc.perform(delete("/api/v1/episodes/progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void shouldValidateMediaReviewFlowAndUserScopedAuthorization() throws Exception {
        String user1Suffix = UUID.randomUUID().toString().substring(0, 8);
        String user2Suffix = UUID.randomUUID().toString().substring(0, 8);

        JsonNode user1Register = performRegister("u1." + user1Suffix + "@example.com", "user1" + user1Suffix, "password123");
        String user1Token = performLogin("u1." + user1Suffix + "@example.com", "password123").get("token").asText();
        JsonNode user2Register = performRegister("u2." + user2Suffix + "@example.com", "user2" + user2Suffix, "password123");
        String user2Token = performLogin("u2." + user2Suffix + "@example.com", "password123").get("token").asText();

        mockMvc.perform(post("/api/v1/reviews/media")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"mediaType":"ANIME","score":9,"title":"Excelente","content":"Muito bom","containsSpoiler":false}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.externalMediaId").value(20))
                .andExpect(jsonPath("$.mediaType").value("ANIME"))
                .andExpect(jsonPath("$.score").value(9));

        mockMvc.perform(post("/api/v1/reviews/media")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"mediaType":"ANIME","score":8,"title":"Duplicada","content":"Duplicada","containsSpoiler":false}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));

        mockMvc.perform(get("/api/v1/reviews/media/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].userId").value(user1Register.get("userId").asText()));

        mockMvc.perform(get("/api/v1/reviews/media/by-media/20")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user2Token))
                        .param("type", "ANIME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].externalMediaId").value(20));

        mockMvc.perform(get("/api/v1/reviews/media/by-user/" + user1Register.get("userId").asText())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user2Token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/reviews/media/by-user/" + user1Register.get("userId").asText())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        int noTokenStatus = mockMvc.perform(get("/api/v1/reviews/media/me"))
                .andReturn()
                .getResponse()
                .getStatus();
        assertEquals(401, noTokenStatus);
    }

    @Test
    void shouldValidateRankingsAndEmptyStates() throws Exception {
        String user1Token = createUserAndLoginToken();
        String user2Token = createUserAndLoginToken();
        String user3Token = createUserAndLoginToken();

        mockMvc.perform(get("/api/v1/rankings/media/999/summary")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .param("type", "ANIME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.externalMediaId").value(999))
                .andExpect(jsonPath("$.mediaType").value("ANIME"))
                .andExpect(jsonPath("$.avgScore").value(0.0))
                .andExpect(jsonPath("$.totalReviews").value(0));

        mockMvc.perform(get("/api/v1/rankings/media/top")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .param("type", "ANIME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        createMediaReview(user1Token, 20L, (short) 10);
        createMediaReview(user2Token, 20L, (short) 8);
        createMediaReview(user3Token, 30L, (short) 7);

        mockMvc.perform(get("/api/v1/rankings/media/20/summary")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .param("type", "ANIME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.externalMediaId").value(20))
                .andExpect(jsonPath("$.avgScore").value(9.0))
                .andExpect(jsonPath("$.totalReviews").value(2));

        mockMvc.perform(get("/api/v1/rankings/media/top")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .param("type", "ANIME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].externalMediaId").value(20))
                .andExpect(jsonPath("$[0].totalReviews").value(2))
                .andExpect(jsonPath("$[1].externalMediaId").value(30));
    }

    @Test
    void shouldValidateEpisodeReviewFlowAndEpisodeRanking() throws Exception {
        String user1Token = createUserAndLoginToken();
        String user2Token = createUserAndLoginToken();

        MvcResult createResult = mockMvc.perform(post("/api/v1/reviews/episodes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"episodeNumber":1,"score":8,"content":"Bom episódio"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.externalMediaId").value(20))
                .andExpect(jsonPath("$.episodeNumber").value(1))
                .andReturn();
        String reviewId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/reviews/episodes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"episodeNumber":1,"score":7,"content":"Duplicado"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));

        mockMvc.perform(post("/api/v1/reviews/episodes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user2Token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"episodeNumber":1,"score":6,"content":"Opinião alternativa"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/reviews/episodes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user2Token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":20,"episodeNumber":2,"score":10,"content":"Melhor episódio"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/v1/reviews/episodes/" + reviewId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"score":9,"content":"Atualizada"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(9));

        mockMvc.perform(get("/api/v1/reviews/episodes/20/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(delete("/api/v1/reviews/episodes/" + reviewId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user2Token)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(delete("/api/v1/reviews/episodes/" + reviewId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/reviews/episodes/20/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get("/api/v1/rankings/media/20/episodes/top")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].episodeNumber").value(2))
                .andExpect(jsonPath("$[0].avgScore").value(10.0))
                .andExpect(jsonPath("$[1].episodeNumber").value(1))
                .andExpect(jsonPath("$[1].avgScore").value(6.0));

        mockMvc.perform(get("/api/v1/rankings/media/999/episodes/top")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user1Token))
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private void createMediaReview(String token, Long externalMediaId, short score) throws Exception {
        mockMvc.perform(post("/api/v1/reviews/media")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"externalMediaId":%d,"mediaType":"ANIME","score":%d,"title":"t","content":"c","containsSpoiler":false}
                                """.formatted(externalMediaId, score)))
                .andExpect(status().isCreated());
    }

    private String createUserAndLoginToken() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "user." + suffix + "@example.com";
        String username = "user" + suffix;
        performRegister(email, username, "password123");
        return performLogin(email, "password123").get("token").asText();
    }

    private JsonNode performRegister(String email, String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","username":"%s","password":"%s"}
                                """.formatted(email, username, password)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode performLogin(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
