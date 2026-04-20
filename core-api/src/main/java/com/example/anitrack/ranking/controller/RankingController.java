package com.example.anitrack.ranking.controller;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.ranking.dto.EpisodeRankingItem;
import com.example.anitrack.ranking.dto.MediaRankingItem;
import com.example.anitrack.ranking.dto.MediaSummaryResponse;
import com.example.anitrack.ranking.service.RankingService;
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
@RequestMapping("/api/v1/rankings")
@RequiredArgsConstructor
@Tag(name = "Rankings", description = "Agregações e rankings de reviews")
public class RankingController {

    private final RankingService rankingService;

    @GetMapping("/media/top")
    @Operation(summary = "Top mídias por tipo")
    public List<MediaRankingItem> topMediaByType(
            @RequestParam MediaType type,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return rankingService.topMediaByType(type, limit);
    }

    @GetMapping("/media/{externalMediaId}/summary")
    @Operation(summary = "Resumo de média e total de reviews da mídia")
    public MediaSummaryResponse summary(
            @PathVariable Long externalMediaId,
            @RequestParam MediaType type
    ) {
        return rankingService.mediaSummary(externalMediaId, type);
    }

    @GetMapping("/media/{externalMediaId}/episodes/top")
    @Operation(summary = "Top episódios de uma mídia")
    public List<EpisodeRankingItem> topEpisodes(
            @PathVariable Long externalMediaId,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return rankingService.topEpisodes(externalMediaId, limit);
    }
}
