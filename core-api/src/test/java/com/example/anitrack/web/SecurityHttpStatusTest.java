package com.example.anitrack.web;

import com.example.anitrack.infrastructure.security.JwtAuthenticationFilter;
import com.example.anitrack.infrastructure.security.JwtTokenProvider;
import com.example.anitrack.infrastructure.security.RestAccessDeniedHandler;
import com.example.anitrack.infrastructure.security.RestAuthenticationEntryPoint;
import com.example.anitrack.infrastructure.security.SecurityConfig;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
import com.example.anitrack.review.controller.ReviewController;
import com.example.anitrack.review.service.EpisodeReviewService;
import com.example.anitrack.review.service.MediaReviewService;
import com.example.anitrack.user.controller.ProfileController;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {ProfileController.class, ReviewController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        CorrelationIdFilter.class
})
class SecurityHttpStatusTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private MediaReviewService mediaReviewService;

    @MockBean
    private EpisodeReviewService episodeReviewService;

    @Test
    @WithAnonymousUser
    void shouldReturn401WhenMissingToken() throws Exception {
        mockMvc.perform(get("/api/v1/profile/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void shouldReturn401WhenTokenIsInvalid() throws Exception {
        when(jwtTokenProvider.parseToken("invalid-token"))
                .thenThrow(new RuntimeException("invalid"));

        mockMvc.perform(get("/api/v1/profile/me")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void shouldReturn401WhenTokenIsExpired() throws Exception {
        when(jwtTokenProvider.parseToken("expired-token"))
                .thenThrow(new ExpiredJwtException(null, null, "expired"));

        mockMvc.perform(get("/api/v1/profile/me")
                        .header("Authorization", "Bearer expired-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void shouldReturn200WhenTokenIsValid() throws Exception {
        UUID userId = UUID.randomUUID();
        Claims claims = Mockito.mock(Claims.class);
        when(claims.getSubject()).thenReturn(userId.toString());
        when(claims.get("email", String.class)).thenReturn("user@example.com");
        when(claims.get("roles", String.class)).thenReturn("ROLE_USER");
        when(jwtTokenProvider.parseToken("valid-user-token")).thenReturn(claims);

        mockMvc.perform(get("/api/v1/profile/me")
                        .header("Authorization", "Bearer valid-user-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("user@example.com"));
    }

    @Test
    void shouldReturn403WhenAuthenticatedUserHasNoRequiredRole() throws Exception {
        UUID userId = UUID.randomUUID();
        Claims claims = Mockito.mock(Claims.class);
        when(claims.getSubject()).thenReturn(userId.toString());
        when(claims.get("email", String.class)).thenReturn("user@example.com");
        when(claims.get("roles", String.class)).thenReturn("ROLE_VIEWER");
        when(jwtTokenProvider.parseToken("valid-viewer-token")).thenReturn(claims);
        when(mediaReviewService.listByUser(Mockito.any(), Mockito.any())).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/reviews/media/me")
                        .header("Authorization", "Bearer valid-viewer-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
