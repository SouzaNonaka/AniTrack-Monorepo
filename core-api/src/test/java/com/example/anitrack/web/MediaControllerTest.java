package com.example.anitrack.web;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.security.JwtTokenProvider;
import com.example.anitrack.media.controller.MediaController;
import com.example.anitrack.media.dto.MediaSearchItem;
import com.example.anitrack.media.service.MediaCatalogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MediaController.class)
@AutoConfigureMockMvc(addFilters = false)
class MediaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MediaCatalogService mediaCatalogService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    void shouldKeepSearchEndpointContract() throws Exception {
        when(mediaCatalogService.search("Naruto", MediaType.ANIME, 1, 10))
                .thenReturn(List.of(
                        new MediaSearchItem(20L, "Naruto", MediaType.ANIME, "https://cdn/naruto.jpg"),
                        new MediaSearchItem(1735L, "Naruto Shippuden", MediaType.ANIME, "https://cdn/naruto-shippuden.jpg")
                ));

        mockMvc.perform(get("/api/v1/media/search")
                        .param("query", "Naruto")
                        .param("type", "ANIME")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].externalMediaId").value(20))
                .andExpect(jsonPath("$[0].title").value("Naruto"))
                .andExpect(jsonPath("$[0].mediaType").value("ANIME"))
                .andExpect(jsonPath("$[0].coverImageUrl").exists());
    }
}
