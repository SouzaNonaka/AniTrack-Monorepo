package com.example.anitrack.episode.controller;

import com.example.anitrack.episode.dto.EpisodeProgressResponse;
import com.example.anitrack.episode.dto.MarkEpisodeProgressRequest;
import com.example.anitrack.episode.service.EpisodeProgressService;
import com.example.anitrack.infrastructure.security.JwtPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/episodes/progress")
@RequiredArgsConstructor
@Tag(name = "Episode Progress", description = "Progresso de episódios assistidos")
public class EpisodeProgressController {

    private final EpisodeProgressService episodeProgressService;

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Marcar episódio como assistido")
    public void markWatched(
            @AuthenticationPrincipal JwtPrincipal principal,
            @Valid @RequestBody MarkEpisodeProgressRequest request
    ) {
        episodeProgressService.markWatched(principal.userId(), request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desmarcar episódio assistido")
    public void unmarkWatched(
            @AuthenticationPrincipal JwtPrincipal principal,
            @Valid @RequestBody MarkEpisodeProgressRequest request
    ) {
        episodeProgressService.unmarkWatched(
                principal.userId(),
                request.externalMediaId(),
                request.episodeNumber()
        );
    }

    @GetMapping("/{externalMediaId}")
    @Operation(summary = "Listar progresso por mídia")
    public EpisodeProgressResponse listProgress(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable Long externalMediaId
    ) {
        return episodeProgressService.listProgress(principal.userId(), externalMediaId);
    }
}
