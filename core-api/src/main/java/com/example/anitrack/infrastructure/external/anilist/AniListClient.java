package com.example.anitrack.infrastructure.external.anilist;

import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.infrastructure.external.anilist.dto.AniListMediaSnapshot;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
import com.example.anitrack.media.dto.MediaSearchItem;
import com.example.anitrack.media.search.MediaSearchFetchPlan;
import com.example.anitrack.media.search.MediaSearchRelevanceRanker;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class AniListClient {

    private final WebClient webClient;
    private final Duration requestTimeout;
    private final int retryMaxAttempts;
    private final Duration retryBackoff;
    private final MediaSearchFetchPlan fetchPlan;
    private final MediaSearchRelevanceRanker relevanceRanker;
    private final AniListResiliencePolicy resiliencePolicy;
    private final boolean searchFallbackEnabled;

    public AniListClient(
            @Value("${anitrack.anilist.base-url}") String baseUrl,
            @Value("${anitrack.anilist.timeout-ms:3000}") long timeoutMs,
            @Value("${anitrack.anilist.retry-max-attempts:2}") int retryMaxAttempts,
            @Value("${anitrack.anilist.retry-backoff-ms:200}") long retryBackoffMs,
            @Value("${anitrack.anilist.search-fallback-enabled:true}") boolean searchFallbackEnabled,
            MediaSearchFetchPlan fetchPlan,
            MediaSearchRelevanceRanker relevanceRanker,
            AniListResiliencePolicy resiliencePolicy
    ) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
        this.requestTimeout = Duration.ofMillis(timeoutMs);
        this.retryMaxAttempts = retryMaxAttempts;
        this.retryBackoff = Duration.ofMillis(retryBackoffMs);
        this.searchFallbackEnabled = searchFallbackEnabled;
        this.fetchPlan = fetchPlan;
        this.relevanceRanker = relevanceRanker;
        this.resiliencePolicy = resiliencePolicy;
    }

    @SuppressWarnings("unchecked")
    public AniListMediaSnapshot fetchMedia(Long externalId, MediaType type) {
        return resiliencePolicy.execute(
                "fetchMedia",
                () -> doFetchMedia(externalId, type),
                null
        );
    }

    @SuppressWarnings("unchecked")
    private AniListMediaSnapshot doFetchMedia(Long externalId, MediaType type) {
        String gql = "query($id:Int,$type:MediaType){ Media(id:$id,type:$type){ id title{romaji} episodes chapters nextAiringEpisode{episode} } }";
        Map<String, Object> payload = Map.of(
                "query", gql,
                "variables", Map.of("id", externalId.intValue(), "type", type.name())
        );
        Map<String, Object> raw = executeGraphQl(payload, "fetchMedia", externalId, type);

        Map<String, Object> data = (Map<String, Object>) raw.get("data");
        Map<String, Object> media = data == null ? null : (Map<String, Object>) data.get("Media");
        if (media == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Midia nao encontrada na AniList");
        }

        Map<String, Object> title = (Map<String, Object>) media.get("title");
        Map<String, Object> nextAiring = (Map<String, Object>) media.get("nextAiringEpisode");

        return new AniListMediaSnapshot(
                ((Number) media.get("id")).longValue(),
                title == null ? null : (String) title.get("romaji"),
                media.get("episodes") == null ? null : ((Number) media.get("episodes")).intValue(),
                media.get("chapters") == null ? null : ((Number) media.get("chapters")).intValue(),
                nextAiring == null || nextAiring.get("episode") == null ? null : ((Number) nextAiring.get("episode")).intValue()
        );
    }

    @SuppressWarnings("unchecked")
    public List<MediaSearchItem> searchMedia(String query, MediaType type, int page, int size) {
        return resiliencePolicy.execute(
                "searchMedia",
                () -> doSearchMedia(query, type, page, size),
                searchFallbackEnabled ? List::of : null
        );
    }

    @SuppressWarnings("unchecked")
    private List<MediaSearchItem> doSearchMedia(String query, MediaType type, int page, int size) {
        String gql = "query($search:String,$type:MediaType,$page:Int,$perPage:Int){ Page(page:$page,perPage:$perPage){ media(search:$search,type:$type){ id type title{romaji english native} coverImage{large} } } }";
        String normalizedQuery = relevanceRanker.normalize(query);
        String effectiveQuery = normalizedQuery.isBlank() ? query.trim() : normalizedQuery;
        int responseSize = fetchPlan.responseSize(size);
        int externalFetchSize = fetchPlan.externalFetchSize(responseSize, effectiveQuery);
        Map<String, Object> payload = Map.of(
                "query", gql,
                "variables", Map.of("search", effectiveQuery, "type", type.name(), "page", page, "perPage", externalFetchSize)
        );

        Map<String, Object> raw = executeGraphQl(payload, "searchMedia", null, type);

        Map<String, Object> data = (Map<String, Object>) raw.get("data");
        Map<String, Object> pageObj = data == null ? null : (Map<String, Object>) data.get("Page");
        List<Map<String, Object>> mediaList = pageObj == null ? List.of() : (List<Map<String, Object>>) pageObj.get("media");
        if (mediaList == null) {
            return List.of();
        }

        List<MediaSearchRelevanceRanker.ScoredMedia> rankedCandidates = mediaList.stream()
                .map(item -> {
                    Map<String, Object> title = (Map<String, Object>) item.get("title");
                    Map<String, Object> cover = (Map<String, Object>) item.get("coverImage");
                    String romaji = title == null ? null : (String) title.get("romaji");
                    String english = title == null ? null : (String) title.get("english");
                    String nativeTitle = title == null ? null : (String) title.get("native");
                    String primary = firstNonBlank(romaji, english, nativeTitle);
                    return new MediaSearchRelevanceRanker.ScoredMedia(
                            ((Number) item.get("id")).longValue(),
                            primary,
                            Arrays.asList(romaji, english, nativeTitle),
                            MediaType.valueOf((String) item.get("type")),
                            cover == null ? null : (String) cover.get("large"),
                            0
                    );
                })
                .toList();

        return relevanceRanker.rank(effectiveQuery, rankedCandidates).stream()
                .limit(responseSize)
                .map(item -> new MediaSearchItem(
                        item.externalMediaId(),
                        item.primaryTitle(),
                        item.mediaType(),
                        item.coverImageUrl()
                ))
                .toList();
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> executeGraphQl(Map<String, Object> payload, String operation, Long externalId, MediaType type) {
        Map<String, Object> raw = webClient.post()
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .onStatus(
                        status -> status.is4xxClientError() || status.is5xxServerError(),
                        response -> response.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .flatMap(body -> {
                                    HttpStatus status = HttpStatus.resolve(response.statusCode().value());
                                    HttpStatus mapped = status == null ? HttpStatus.BAD_GATEWAY : status;
                                    log.warn(
                                            "event=anilist_http_error operation={} status={} externalId={} type={} correlationId={} body={}",
                                            operation,
                                            response.statusCode().value(),
                                            externalId,
                                            type,
                                            correlationId(),
                                            body
                                    );
                                    return Mono.error(new BusinessException(mapped, ErrorCode.BUSINESS_RULE_VIOLATION,
                                            "Falha na comunicacao com AniList"));
                                })
                )
                .bodyToMono(Map.class)
                .timeout(requestTimeout)
                .retryWhen(Retry.backoff(retryMaxAttempts, retryBackoff)
                        .filter(this::isRetriable)
                        .onRetryExhaustedThrow((spec, signal) ->
                                new BusinessException(HttpStatus.BAD_GATEWAY, ErrorCode.BUSINESS_RULE_VIOLATION,
                                        "AniList indisponivel apos tentativas de retry")))
                .block();

        if (raw == null) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Resposta vazia da AniList");
        }

        List<Map<String, Object>> errors = (List<Map<String, Object>>) raw.get("errors");
        if (errors != null && !errors.isEmpty()) {
            String message = String.valueOf(errors.get(0).getOrDefault("message", "Erro GraphQL da AniList"));
            log.warn(
                    "event=anilist_graphql_error operation={} externalId={} type={} correlationId={} message={}",
                    operation,
                    externalId,
                    type,
                    correlationId(),
                    message
            );
            throw new BusinessException(HttpStatus.BAD_GATEWAY, ErrorCode.BUSINESS_RULE_VIOLATION,
                    "AniList retornou erro GraphQL: " + message);
        }

        if (!raw.containsKey("data") || raw.get("data") == null) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Resposta invalida da AniList: campo data ausente");
        }

        return raw;
    }

    private boolean isRetriable(Throwable throwable) {
        return !(throwable instanceof BusinessException);
    }

    private String correlationId() {
        return MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    }
}

