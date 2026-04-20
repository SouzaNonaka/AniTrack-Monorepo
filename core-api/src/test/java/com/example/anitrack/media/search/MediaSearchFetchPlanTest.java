package com.example.anitrack.media.search;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MediaSearchFetchPlanTest {

    private final MediaSearchFetchPlan fetchPlan = new MediaSearchFetchPlan();

    @Test
    void shouldFetchLargerWindowThanRequestedSize() {
        int requested = 10;
        int external = fetchPlan.externalFetchSize(requested, "naruto");

        assertTrue(external > requested);
        assertEquals(30, external);
    }

    @Test
    void shouldIncreaseWindowForShortQuery() {
        int normal = fetchPlan.externalFetchSize(10, "naruto");
        int shortQuery = fetchPlan.externalFetchSize(10, "nar");

        assertTrue(shortQuery > normal);
        assertEquals(50, shortQuery);
    }

    @Test
    void shouldRespectMaximumFetchCap() {
        int external = fetchPlan.externalFetchSize(40, "nar");
        assertEquals(50, external);
    }

    @Test
    void shouldNormalizeResponseSizeLowerBound() {
        assertEquals(1, fetchPlan.responseSize(0));
        assertEquals(1, fetchPlan.responseSize(-5));
        assertEquals(7, fetchPlan.responseSize(7));
    }
}
