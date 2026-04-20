package com.example.anitrack.media.search;

import org.springframework.stereotype.Component;

@Component
public class MediaSearchFetchPlan {

    static final int DEFAULT_MULTIPLIER = 3;
    static final int SHORT_QUERY_MULTIPLIER = 5;
    static final int MIN_FETCH_SIZE = 25;
    static final int MIN_SHORT_QUERY_FETCH_SIZE = 35;
    static final int MAX_FETCH_SIZE = 50;

    public int externalFetchSize(int requestedSize, String normalizedQuery) {
        int safeRequestedSize = Math.max(1, requestedSize);
        int baseSize = Math.max(safeRequestedSize * DEFAULT_MULTIPLIER, MIN_FETCH_SIZE);

        if (isShortQuery(normalizedQuery)) {
            baseSize = Math.max(safeRequestedSize * SHORT_QUERY_MULTIPLIER, MIN_SHORT_QUERY_FETCH_SIZE);
        }

        return Math.min(baseSize, MAX_FETCH_SIZE);
    }

    public int responseSize(int requestedSize) {
        return Math.max(1, requestedSize);
    }

    private boolean isShortQuery(String normalizedQuery) {
        return normalizedQuery != null && normalizedQuery.length() <= 3;
    }
}
