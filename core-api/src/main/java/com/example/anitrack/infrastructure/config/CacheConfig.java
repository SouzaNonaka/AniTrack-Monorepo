package com.example.anitrack.infrastructure.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String ANILIST_SEARCH_CACHE = "anilistSearch";
    public static final String ANILIST_MEDIA_DETAILS_CACHE = "anilistMediaDetails";

    @Bean
    public CacheManager cacheManager(
            @Value("${anitrack.cache.anilist.search-ttl-seconds:30}") long searchTtlSeconds,
            @Value("${anitrack.cache.anilist.details-ttl-seconds:300}") long detailsTtlSeconds
    ) {
        CaffeineCache searchCache = new CaffeineCache(
                ANILIST_SEARCH_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(Duration.ofSeconds(searchTtlSeconds))
                        .maximumSize(2_000)
                        .build()
        );

        CaffeineCache detailsCache = new CaffeineCache(
                ANILIST_MEDIA_DETAILS_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(Duration.ofSeconds(detailsTtlSeconds))
                        .maximumSize(2_000)
                        .build()
        );

        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(searchCache, detailsCache));
        return manager;
    }
}
