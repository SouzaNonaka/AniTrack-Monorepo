package com.example.anitrack.media.search;

import com.example.anitrack.contracts.enums.MediaType;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class MediaSearchRelevanceRanker {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALNUM = Pattern.compile("[^\\p{Alnum}\\s]");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");

    public List<ScoredMedia> rank(String query, List<ScoredMedia> candidates) {
        String normalizedQuery = normalize(query);
        if (normalizedQuery.isBlank()) {
            return candidates.stream()
                    .sorted(Comparator.comparing(ScoredMedia::externalMediaId))
                    .toList();
        }

        return candidates.stream()
                .map(c -> c.withScore(scoreCandidate(normalizedQuery, c)))
                .sorted(
                        Comparator.comparingInt(ScoredMedia::score).reversed()
                                .thenComparing(c -> normalize(c.primaryTitle()))
                                .thenComparing(ScoredMedia::externalMediaId)
                )
                .toList();
    }

    public int scoreCandidate(String normalizedQuery, ScoredMedia candidate) {
        int best = 20;
        boolean shortQuery = normalizedQuery.length() <= 3;
        for (String rawTitle : candidate.allTitles()) {
            String title = normalize(rawTitle);
            if (title.isBlank()) {
                continue;
            }
            best = Math.max(best, scoreTitle(normalizedQuery, title, shortQuery));
        }
        return best;
    }

    public String normalize(String input) {
        if (input == null) {
            return "";
        }
        String value = input.trim().toLowerCase(Locale.ROOT);
        value = Normalizer.normalize(value, Normalizer.Form.NFD);
        value = DIACRITICS.matcher(value).replaceAll("");
        value = NON_ALNUM.matcher(value).replaceAll(" ");
        value = MULTI_SPACE.matcher(value).replaceAll(" ").trim();
        return value;
    }

    private int scoreTitle(String normalizedQuery, String normalizedTitle, boolean shortQuery) {
        if (normalizedTitle.equals(normalizedQuery)) {
            return 100;
        }
        if (normalizedTitle.startsWith(normalizedQuery)) {
            return shortQuery ? 92 : 80;
        }
        if (startsAnyWordWith(normalizedTitle, normalizedQuery)) {
            return shortQuery ? 78 : 65;
        }
        if (containsAsWholeWord(normalizedTitle, normalizedQuery)) {
            return 60;
        }
        if (normalizedTitle.contains(normalizedQuery)) {
            return shortQuery ? 28 : 40;
        }
        return 20;
    }

    private boolean containsAsWholeWord(String normalizedTitle, String normalizedQuery) {
        String paddedTitle = " " + normalizedTitle + " ";
        String paddedQuery = " " + normalizedQuery + " ";
        return paddedTitle.contains(paddedQuery);
    }

    private boolean startsAnyWordWith(String normalizedTitle, String normalizedQuery) {
        for (String token : normalizedTitle.split(" ")) {
            if (token.startsWith(normalizedQuery)) {
                return true;
            }
        }
        return false;
    }

    public record ScoredMedia(
            Long externalMediaId,
            String primaryTitle,
            List<String> allTitles,
            MediaType mediaType,
            String coverImageUrl,
            int score
    ) {
        public ScoredMedia withScore(int value) {
            return new ScoredMedia(externalMediaId, primaryTitle, allTitles, mediaType, coverImageUrl, value);
        }
    }
}
