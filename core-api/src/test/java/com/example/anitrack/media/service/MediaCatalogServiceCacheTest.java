package com.example.anitrack.media.service;

import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.config.CacheConfig;
import com.example.anitrack.infrastructure.external.anilist.AniListClient;
import com.example.anitrack.infrastructure.external.anilist.dto.AniListMediaSnapshot;
import com.example.anitrack.media.dto.MediaSearchItem;
import com.example.anitrack.media.search.MediaSearchRelevanceRanker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.cache.CacheManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(
        classes = {
                CacheConfig.class,
                MediaCatalogService.class,
                MediaSearchRelevanceRanker.class
        }
)
class MediaCatalogServiceCacheTest {

    @Autowired
    private MediaCatalogService mediaCatalogService;

    @Autowired
    private CacheManager cacheManager;

    @MockBean
    private AniListClient aniListClient;

    @BeforeEach
    void clearCaches() {
        cacheManager.getCacheNames()
                .forEach(name -> {
                    if (cacheManager.getCache(name) != null) {
                        cacheManager.getCache(name).clear();
                    }
                });
    }

    @Test
    void shouldCacheSearchResultsAndAvoidDuplicateExternalCall() {
        List<MediaSearchItem> expected = List.of(
                new MediaSearchItem(20L, "Naruto", MediaType.ANIME, "cover")
        );
        when(aniListClient.searchMedia("Naruto", MediaType.ANIME, 1, 10)).thenReturn(expected);

        List<MediaSearchItem> first = mediaCatalogService.search("Naruto", MediaType.ANIME, 1, 10);
        List<MediaSearchItem> second = mediaCatalogService.search("Naruto", MediaType.ANIME, 1, 10);

        assertEquals(first, second);
        verify(aniListClient, times(1)).searchMedia("Naruto", MediaType.ANIME, 1, 10);
    }

    @Test
    void shouldReuseCacheForNormalizedEquivalentQuery() {
        List<MediaSearchItem> expected = List.of(
                new MediaSearchItem(20L, "Naruto", MediaType.ANIME, "cover")
        );
        when(aniListClient.searchMedia("Nárútô", MediaType.ANIME, 1, 10)).thenReturn(expected);

        List<MediaSearchItem> first = mediaCatalogService.search("Nárútô", MediaType.ANIME, 1, 10);
        List<MediaSearchItem> second = mediaCatalogService.search(" naruto ", MediaType.ANIME, 1, 10);

        assertEquals(first, second);
        verify(aniListClient, times(1)).searchMedia("Nárútô", MediaType.ANIME, 1, 10);
    }

    @Test
    void shouldCacheMediaDetails() {
        AniListMediaSnapshot snapshot = new AniListMediaSnapshot(20L, "Naruto", 220, null, null);
        when(aniListClient.fetchMedia(20L, MediaType.ANIME)).thenReturn(snapshot);

        AniListMediaSnapshot first = mediaCatalogService.details(20L, MediaType.ANIME);
        AniListMediaSnapshot second = mediaCatalogService.details(20L, MediaType.ANIME);

        assertEquals(first, second);
        verify(aniListClient, times(1)).fetchMedia(20L, MediaType.ANIME);
    }
}
