package com.example.anitrack.web;

import com.example.anitrack.auth.controller.AuthController;
import com.example.anitrack.auth.dto.AuthResponse;
import com.example.anitrack.auth.service.AuthService;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.security.JwtAuthenticationFilter;
import com.example.anitrack.infrastructure.security.JwtTokenProvider;
import com.example.anitrack.infrastructure.security.RestAccessDeniedHandler;
import com.example.anitrack.infrastructure.security.RestAuthenticationEntryPoint;
import com.example.anitrack.infrastructure.security.SecurityConfig;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
import com.example.anitrack.infrastructure.web.RateLimitFilter;
import com.example.anitrack.media.controller.MediaController;
import com.example.anitrack.media.dto.MediaSearchItem;
import com.example.anitrack.media.service.MediaCatalogService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, MediaController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        CorrelationIdFilter.class,
        RateLimitFilter.class
})
@TestPropertySource(properties = {
        "anitrack.rate-limit.auth.max-requests=2",
        "anitrack.rate-limit.auth.window-seconds=60",
        "anitrack.rate-limit.media-search.max-requests=2",
        "anitrack.rate-limit.media-search.window-seconds=60",
        "anitrack.rate-limit.trusted-proxies=127.0.0.1,::1"
})
class RateLimitFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private AuthService authService;

    @MockBean
    private MediaCatalogService mediaCatalogService;

    @Test
    void shouldReturn429ForAuthEndpointAfterLimit() throws Exception {
        UUID userId = UUID.randomUUID();
        when(authService.login(any())).thenReturn(new AuthResponse("token", userId, "user@example.com", "user"));

        String payload = """
                {
                  "email": "user@example.com",
                  "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.10")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.10")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.10")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void shouldReturn429ForMediaSearchAfterLimit() throws Exception {
        Claims claims = Mockito.mock(Claims.class);
        UUID userId = UUID.randomUUID();
        when(claims.getSubject()).thenReturn(userId.toString());
        when(claims.get("email", String.class)).thenReturn("user@example.com");
        when(claims.get("roles", String.class)).thenReturn("ROLE_USER");
        when(jwtTokenProvider.parseToken("valid-token")).thenReturn(claims);

        when(mediaCatalogService.search("Naruto", MediaType.ANIME, 1, 10))
                .thenReturn(List.of(new MediaSearchItem(20L, "Naruto", MediaType.ANIME, "cover")));

        mockMvc.perform(get("/api/v1/media/search")
                        .header("Authorization", "Bearer valid-token")
                        .header("X-Forwarded-For", "198.51.100.20")
                        .param("query", "Naruto")
                        .param("type", "ANIME")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/media/search")
                        .header("Authorization", "Bearer valid-token")
                        .header("X-Forwarded-For", "198.51.100.20")
                        .param("query", "Naruto")
                        .param("type", "ANIME")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/media/search")
                        .header("Authorization", "Bearer valid-token")
                        .header("X-Forwarded-For", "198.51.100.20")
                        .param("query", "Naruto")
                        .param("type", "ANIME")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void shouldIgnoreForwardedForWhenRemoteProxyIsNotTrusted() throws Exception {
        UUID userId = UUID.randomUUID();
        when(authService.login(any())).thenReturn(new AuthResponse("token", userId, "user@example.com", "user"));

        String payload = """
                {
                  "email": "user@example.com",
                  "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.10")
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.10");
                            return request;
                        })
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.11")
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.10");
                            return request;
                        })
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.12")
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.10");
                            return request;
                        })
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }
}
