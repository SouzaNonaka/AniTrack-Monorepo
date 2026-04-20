package com.example.anitrack.media.service;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.config.CacheConfig;
import com.example.anitrack.infrastructure.external.anilist.AniListClient;
import com.example.anitrack.infrastructure.external.anilist.dto.AniListMediaSnapshot;
import com.example.anitrack.media.dto.MediaSearchItem;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MediaCatalogService {

    private final AniListClient aniListClient;

    @Cacheable(
            cacheNames = CacheConfig.ANILIST_SEARCH_CACHE,
            key = "@mediaSearchRelevanceRanker.normalize(#query) + '|' + #type + '|' + #page + '|' + #size",
            unless = "#result == null"
    )
    public List<MediaSearchItem> search(String query, MediaType type, int page, int size) {
        return aniListClient.searchMedia(query, type, page, size);
    }

    @Cacheable(
            cacheNames = CacheConfig.ANILIST_MEDIA_DETAILS_CACHE,
            key = "#externalMediaId + '|' + #type",
            unless = "#result == null"
    )
    public AniListMediaSnapshot details(Long externalMediaId, MediaType type) {
        return aniListClient.fetchMedia(externalMediaId, type);
    }
}
