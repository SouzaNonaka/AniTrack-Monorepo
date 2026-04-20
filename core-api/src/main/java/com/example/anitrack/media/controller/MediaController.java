package com.example.anitrack.media.controller;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.external.anilist.dto.AniListMediaSnapshot;
import com.example.anitrack.media.dto.MediaDetailsResponse;
import com.example.anitrack.media.dto.MediaSearchItem;
import com.example.anitrack.media.service.MediaCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
@Tag(name = "Media", description = "Consulta de catalogo externo (AniList)")
public class MediaController {

    private final MediaCatalogService mediaCatalogService;

    @GetMapping("/search")
    @Operation(summary = "Buscar midia por nome")
    public List<MediaSearchItem> search(
            @RequestParam("query") String query,
            @RequestParam("type") MediaType type,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size
    ) {
        return mediaCatalogService.search(query, type, page, size);
    }

    @GetMapping("/{externalMediaId}")
    @Operation(summary = "Buscar detalhes de midia por ID externo")
    public MediaDetailsResponse details(@PathVariable Long externalMediaId, @RequestParam MediaType type) {
        AniListMediaSnapshot snapshot = mediaCatalogService.details(externalMediaId, type);
        return new MediaDetailsResponse(
                snapshot.id(),
                type,
                snapshot.title(),
                snapshot.episodes(),
                snapshot.chapters(),
                snapshot.nextAiringEpisode()
        );
    }
}
