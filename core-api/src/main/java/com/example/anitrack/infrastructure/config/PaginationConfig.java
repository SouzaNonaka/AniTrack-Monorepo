package com.example.anitrack.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.config.PageableHandlerMethodArgumentResolverCustomizer;

@Configuration
public class PaginationConfig {

    @Bean
    public PageableHandlerMethodArgumentResolverCustomizer paginationCustomizer(
            @Value("${anitrack.pagination.default-page-size:20}") int defaultPageSize,
            @Value("${anitrack.pagination.max-page-size:100}") int maxPageSize
    ) {
        int safeDefaultPageSize = Math.max(1, defaultPageSize);
        int safeMaxPageSize = Math.max(safeDefaultPageSize, maxPageSize);
        return resolver -> {
            resolver.setFallbackPageable(PageRequest.of(0, safeDefaultPageSize));
            resolver.setMaxPageSize(safeMaxPageSize);
            resolver.setOneIndexedParameters(false);
        };
    }
}
