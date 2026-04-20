package com.example.anitrack.web;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.security.JwtPrincipal;
import com.example.anitrack.infrastructure.security.JwtTokenProvider;
import com.example.anitrack.review.controller.ReviewController;
import com.example.anitrack.review.dto.CreateEpisodeReviewRequest;
import com.example.anitrack.review.dto.CreateMediaReviewRequest;
import com.example.anitrack.review.dto.EpisodeReviewResponse;
import com.example.anitrack.review.dto.MediaReviewResponse;
import com.example.anitrack.review.service.EpisodeReviewService;
import com.example.anitrack.review.service.MediaReviewService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MediaReviewService mediaReviewService;

    @MockBean
    private EpisodeReviewService episodeReviewService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    private UUID userId;

    @BeforeEach
    void setup() {
        userId = UUID.randomUUID();
        JwtPrincipal principal = new JwtPrincipal(userId, "test@example.com", "ROLE_USER");
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(principal, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void teardown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldCreateMediaReview() throws Exception {
        UUID reviewId = UUID.randomUUID();

        CreateMediaReviewRequest req = new CreateMediaReviewRequest(20L, MediaType.ANIME, (short) 9, "Excelente", "Muito bom", false);
        MediaReviewResponse resp = new MediaReviewResponse(reviewId, userId, 20L, MediaType.ANIME, (short) 9, "Excelente", "Muito bom");

        when(mediaReviewService.create(eq(userId), any(CreateMediaReviewRequest.class))).thenReturn(resp);

        mockMvc.perform(post("/api/v1/reviews/media")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(reviewId.toString()));
    }

    @Test
    void shouldReturnConflictForEpisodeReviewDuplicate() throws Exception {
        CreateEpisodeReviewRequest req = new CreateEpisodeReviewRequest(20L, 5, (short) 8, "Bom episodio");

        when(episodeReviewService.create(eq(userId), any(CreateEpisodeReviewRequest.class)))
                .thenThrow(new BusinessException(HttpStatus.CONFLICT, ErrorCode.CONFLICT, "Review de episodio ja existe"));

        mockMvc.perform(post("/api/v1/reviews/episodes")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void shouldListMyEpisodeReviews() throws Exception {
        EpisodeReviewResponse resp = new EpisodeReviewResponse(UUID.randomUUID(), userId, 20L, 1, (short) 9, "Excelente");
        when(episodeReviewService.listByUser(eq(userId), any()))
                .thenReturn(new PageImpl<>(List.of(resp)));

        mockMvc.perform(get("/api/v1/reviews/episodes/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].userId").value(userId.toString()));
    }

    @Test
    void shouldForbidEpisodeReviewsByUserWhenAccessingAnotherUser() throws Exception {
        UUID otherUserId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/reviews/episodes/by-user/" + otherUserId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void shouldListEpisodeReviewsByOwnUser() throws Exception {
        EpisodeReviewResponse resp = new EpisodeReviewResponse(UUID.randomUUID(), userId, 20L, 2, (short) 8, "Bom");
        when(episodeReviewService.listByUser(eq(userId), any()))
                .thenReturn(new PageImpl<>(List.of(resp)));

        mockMvc.perform(get("/api/v1/reviews/episodes/by-user/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].episodeNumber").value(2));

        verify(episodeReviewService).listByUser(eq(userId), any());
    }
}
