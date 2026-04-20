package com.example.anitrack.web;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.contracts.enums.FollowStatus;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.follow.controller.FollowController;
import com.example.anitrack.follow.dto.CreateFollowRequest;
import com.example.anitrack.follow.dto.FollowResponse;
import com.example.anitrack.follow.service.FollowService;
import com.example.anitrack.infrastructure.security.JwtPrincipal;
import com.example.anitrack.infrastructure.security.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FollowController.class)
@AutoConfigureMockMvc(addFilters = false)
class FollowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FollowService followService;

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
    void shouldCreateFollow() throws Exception {
        UUID followId = UUID.randomUUID();
        CreateFollowRequest req = new CreateFollowRequest(20L, MediaType.ANIME, FollowStatus.WATCHING);
        FollowResponse resp = new FollowResponse(followId, 20L, MediaType.ANIME, FollowStatus.WATCHING, true);

        when(followService.follow(eq(userId), any(CreateFollowRequest.class))).thenReturn(resp);

        mockMvc.perform(post("/api/v1/follows")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(followId.toString()));
    }

    @Test
    void shouldReturnConflictWhenAlreadyFollowed() throws Exception {
        CreateFollowRequest req = new CreateFollowRequest(20L, MediaType.ANIME, FollowStatus.WATCHING);

        when(followService.follow(eq(userId), any(CreateFollowRequest.class)))
                .thenThrow(new BusinessException(HttpStatus.CONFLICT, ErrorCode.CONFLICT, "Mídia já seguida ativamente"));

        mockMvc.perform(post("/api/v1/follows")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }
}
