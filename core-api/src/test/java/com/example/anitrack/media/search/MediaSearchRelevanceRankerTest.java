package com.example.anitrack.media.search;

import com.example.anitrack.contracts.enums.MediaType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MediaSearchRelevanceRankerTest {

    private final MediaSearchRelevanceRanker ranker = new MediaSearchRelevanceRanker();

    @Test
    void shouldPrioritizeExactMatchBeforeVariants() {
        List<MediaSearchRelevanceRanker.ScoredMedia> ranked = ranker.rank("Naruto", List.of(
                candidate(2L, "Naruto Shippuden", List.of("Naruto Shippuden")),
                candidate(1L, "Naruto", List.of("Naruto")),
                candidate(3L, "Road to Naruto", List.of("Road to Naruto"))
        ));

        assertEquals(1L, ranked.getFirst().externalMediaId());
    }

    @Test
    void shouldPrioritizePrefixOverMiddleSubstring() {
        List<MediaSearchRelevanceRanker.ScoredMedia> ranked = ranker.rank("naruto", List.of(
                candidate(10L, "The Last Naruto Movie", List.of("The Last Naruto Movie")),
                candidate(11L, "Naruto Legacy", List.of("Naruto Legacy"))
        ));

        assertEquals(11L, ranked.getFirst().externalMediaId());
    }

    @Test
    void shouldNormalizeInputForEquivalentQueries() {
        List<MediaSearchRelevanceRanker.ScoredMedia> candidates = List.of(
                candidate(1L, "Naruto", List.of("Naruto")),
                candidate(2L, "Boruto Naruto Next Generations", List.of("Boruto Naruto Next Generations"))
        );

        List<Long> q1 = ranker.rank("Naruto", candidates).stream().map(MediaSearchRelevanceRanker.ScoredMedia::externalMediaId).toList();
        List<Long> q2 = ranker.rank(" naruto ", candidates).stream().map(MediaSearchRelevanceRanker.ScoredMedia::externalMediaId).toList();
        List<Long> q3 = ranker.rank("NARUTO", candidates).stream().map(MediaSearchRelevanceRanker.ScoredMedia::externalMediaId).toList();

        assertEquals(q1, q2);
        assertEquals(q2, q3);
    }

    @Test
    void shouldConsiderAllTitleVariantsForScoring() {
        List<MediaSearchRelevanceRanker.ScoredMedia> ranked = ranker.rank("attack on titan", List.of(
                candidate(1L, "Shingeki no Kyojin", List.of("Shingeki no Kyojin", "Attack on Titan", "Shingeki no Kyojin Native")),
                candidate(2L, "Attackers", List.of("Attackers"))
        ));

        assertEquals(1L, ranked.getFirst().externalMediaId());
    }

    @Test
    void shouldPrioritizeShortQueryPrefixStrongly() {
        List<MediaSearchRelevanceRanker.ScoredMedia> ranked = ranker.rank("Nar", List.of(
                candidate(3L, "Planetary Archive", List.of("Planetary Archive")),
                candidate(1L, "Naruto", List.of("Naruto")),
                candidate(2L, "Lunar Echoes", List.of("Lunar Echoes"))
        ));

        assertEquals(1L, ranked.getFirst().externalMediaId());
    }

    @Test
    void shouldPromoteRelevantItemEvenWhenItAppearsLateInCandidates() {
        List<MediaSearchRelevanceRanker.ScoredMedia> ranked = ranker.rank("Nar", List.of(
                candidate(100L, "Planetary Archive", List.of("Planetary Archive")),
                candidate(101L, "Linear Saga", List.of("Linear Saga")),
                candidate(20L, "Naruto", List.of("Naruto"))
        ));

        List<Long> topTwo = ranked.stream()
                .limit(2)
                .map(MediaSearchRelevanceRanker.ScoredMedia::externalMediaId)
                .toList();

        assertEquals(List.of(20L, 101L), topTwo);
    }

    @Test
    void shouldBeDeterministicWhenScoresTie() {
        List<MediaSearchRelevanceRanker.ScoredMedia> ranked = ranker.rank("naruto", List.of(
                candidate(3L, "Naruto Story", List.of("Naruto Story")),
                candidate(2L, "Naruto Story", List.of("Naruto Story")),
                candidate(1L, "Naruto Story", List.of("Naruto Story"))
        ));

        assertEquals(List.of(1L, 2L, 3L),
                ranked.stream().map(MediaSearchRelevanceRanker.ScoredMedia::externalMediaId).toList());
    }

    private MediaSearchRelevanceRanker.ScoredMedia candidate(Long id, String title, List<String> allTitles) {
        return new MediaSearchRelevanceRanker.ScoredMedia(id, title, allTitles, MediaType.ANIME, null, 0);
    }
}
