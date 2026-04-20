package com.example.anitrack.web;

import com.example.anitrack.contracts.enums.FollowStatus;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.follow.controller.FollowController;
import com.example.anitrack.follow.dto.FollowResponse;
import com.example.anitrack.follow.service.FollowService;
import com.example.anitrack.infrastructure.config.PaginationConfig;
import com.example.anitrack.infrastructure.security.JwtPrincipal;
import com.example.anitrack.infrastructure.security.JwtTokenProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FollowController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(PaginationConfig.class)
@TestPropertySource(properties = {
        "anitrack.pagination.default-page-size=20",
        "anitrack.pagination.max-page-size=100"
})
class PaginationGovernanceWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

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

        FollowResponse response = new FollowResponse(UUID.randomUUID(), 20L, MediaType.ANIME, FollowStatus.WATCHING, true);
        when(followService.list(eq(userId), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageImpl<>(List.of(response)));
    }

    @AfterEach
    void teardown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldApplyDefaultPageSizeWhenClientDoesNotProvidePagination() throws Exception {
        mockMvc.perform(get("/api/v1/follows"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(followService).list(eq(userId), captor.capture());
        Pageable pageable = captor.getValue();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
    }

    @Test
    void shouldCapPageSizeAtConfiguredMaximum() throws Exception {
        mockMvc.perform(get("/api/v1/follows")
                        .param("page", "0")
                        .param("size", "1000"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(followService).list(eq(userId), captor.capture());
        Pageable pageable = captor.getValue();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(100, pageable.getPageSize());
    }
}
