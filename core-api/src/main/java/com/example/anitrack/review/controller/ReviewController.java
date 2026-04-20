package com.example.anitrack.review.controller;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.security.JwtPrincipal;
import com.example.anitrack.review.dto.CreateEpisodeReviewRequest;
import com.example.anitrack.review.dto.CreateMediaReviewRequest;
import com.example.anitrack.review.dto.EpisodeReviewResponse;
import com.example.anitrack.review.dto.MediaReviewResponse;
import com.example.anitrack.review.dto.UpdateEpisodeReviewRequest;
import com.example.anitrack.review.dto.UpdateMediaReviewRequest;
import com.example.anitrack.review.service.EpisodeReviewService;
import com.example.anitrack.review.service.MediaReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
@Tag(name = "Reviews", description = "Reviews de obra e de episódio")
public class ReviewController {

    private final MediaReviewService mediaReviewService;
    private final EpisodeReviewService episodeReviewService;

    @Operation(summary = "Criar review de obra")
    @PostMapping("/media")
    public ResponseEntity<MediaReviewResponse> createMedia(
            @AuthenticationPrincipal JwtPrincipal principal,
            @Valid @RequestBody CreateMediaReviewRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaReviewService.create(principal.userId(), request));
    }

    @Operation(summary = "Atualizar review de obra")
    @PutMapping("/media/{id}")
    public MediaReviewResponse updateMedia(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateMediaReviewRequest request
    ) {
        return mediaReviewService.update(principal.userId(), id, request);
    }

    @Operation(summary = "Excluir review de obra")
    @DeleteMapping("/media/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMedia(@AuthenticationPrincipal JwtPrincipal principal, @PathVariable("id") UUID id) {
        mediaReviewService.delete(principal.userId(), id);
    }

    @Operation(summary = "Listar reviews da mídia")
    @GetMapping("/media/by-media/{externalMediaId}")
    public Page<MediaReviewResponse> listMediaByMedia(
            @PathVariable("externalMediaId") Long externalMediaId,
            @Parameter(description = "Tipo de mídia (obrigatório)", required = true)
            @RequestParam("type") MediaType type,
            Pageable pageable
    ) {
        return mediaReviewService.listByMedia(externalMediaId, type, pageable);
    }

    @Operation(summary = "Listar reviews de obra do usuário")
    @GetMapping("/media/by-user/{userId}")
    public Page<MediaReviewResponse> listMediaByUser(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("userId") UUID userId,
            Pageable pageable
    ) {
        if (!principal.userId().equals(userId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "Acesso negado a reviews de outro usuário");
        }
        return mediaReviewService.listByUser(userId, pageable);
    }

    @Operation(summary = "Listar minhas reviews de obra")
    @GetMapping("/media/me")
    public Page<MediaReviewResponse> listMyMediaReviews(
            @AuthenticationPrincipal JwtPrincipal principal,
            Pageable pageable
    ) {
        return mediaReviewService.listByUser(principal.userId(), pageable);
    }

    @Operation(summary = "Criar review de episódio")
    @PostMapping("/episodes")
    public ResponseEntity<EpisodeReviewResponse> createEpisode(
            @AuthenticationPrincipal JwtPrincipal principal,
            @Valid @RequestBody CreateEpisodeReviewRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(episodeReviewService.create(principal.userId(), request));
    }

    @Operation(summary = "Atualizar review de episódio")
    @PutMapping("/episodes/{id}")
    public EpisodeReviewResponse updateEpisode(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateEpisodeReviewRequest request
    ) {
        return episodeReviewService.update(principal.userId(), id, request);
    }

    @Operation(summary = "Excluir review de episódio")
    @DeleteMapping("/episodes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEpisode(@AuthenticationPrincipal JwtPrincipal principal, @PathVariable("id") UUID id) {
        episodeReviewService.delete(principal.userId(), id);
    }

    @Operation(summary = "Listar reviews de um episódio")
    @GetMapping("/episodes/{externalMediaId}/{episodeNumber}")
    public Page<EpisodeReviewResponse> listByEpisode(
            @PathVariable("externalMediaId") Long externalMediaId,
            @PathVariable("episodeNumber") Integer episodeNumber,
            Pageable pageable
    ) {
        return episodeReviewService.listByEpisode(externalMediaId, episodeNumber, pageable);
    }

    @Operation(summary = "Listar reviews de episódio do usuário")
    @GetMapping("/episodes/by-user/{userId}")
    public Page<EpisodeReviewResponse> listEpisodeByUser(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("userId") UUID userId,
            Pageable pageable
    ) {
        if (!principal.userId().equals(userId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "Acesso negado a reviews de outro usuário");
        }
        return episodeReviewService.listByUser(userId, pageable);
    }

    @Operation(summary = "Listar minhas reviews de episódio")
    @GetMapping("/episodes/me")
    public Page<EpisodeReviewResponse> listMyEpisodeReviews(
            @AuthenticationPrincipal JwtPrincipal principal,
            Pageable pageable
    ) {
        return episodeReviewService.listByUser(principal.userId(), pageable);
    }
}
