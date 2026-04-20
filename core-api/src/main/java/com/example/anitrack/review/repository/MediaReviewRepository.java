package com.example.anitrack.review.repository;

import com.example.anitrack.review.entity.MediaReview;
import com.example.anitrack.ranking.dto.MediaRankingItem;
import com.example.anitrack.ranking.dto.MediaSummaryResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface MediaReviewRepository extends JpaRepository<MediaReview, UUID> {
    Optional<MediaReview> findByUserIdAndExternalMediaIdAndMediaType(java.util.UUID userId, Long externalMediaId, com.example.anitrack.contracts.enums.MediaType mediaType);
    Optional<MediaReview> findByIdAndUserId(UUID id, UUID userId);
    @EntityGraph(attributePaths = "user")
    Page<MediaReview> findByExternalMediaIdAndMediaType(Long externalMediaId, com.example.anitrack.contracts.enums.MediaType mediaType, Pageable pageable);
    @EntityGraph(attributePaths = "user")
    Page<MediaReview> findByUserId(UUID userId, Pageable pageable);

    @Query("""
            select new com.example.anitrack.ranking.dto.MediaRankingItem(
                mr.externalMediaId,
                avg(cast(mr.score as double)),
                count(mr.id)
            )
            from MediaReview mr
            where mr.mediaType = :mediaType
            group by mr.externalMediaId
            order by avg(cast(mr.score as double)) desc, count(mr.id) desc
            """)
    List<MediaRankingItem> findTopByMediaType(@Param("mediaType") com.example.anitrack.contracts.enums.MediaType mediaType, Pageable pageable);

    @Query("""
            select new com.example.anitrack.ranking.dto.MediaSummaryResponse(
                mr.externalMediaId,
                mr.mediaType,
                avg(cast(mr.score as double)),
                count(mr.id)
            )
            from MediaReview mr
            where mr.externalMediaId = :externalMediaId and mr.mediaType = :mediaType
            group by mr.externalMediaId, mr.mediaType
            """)
    Optional<MediaSummaryResponse> findSummary(@Param("externalMediaId") Long externalMediaId,
                                               @Param("mediaType") com.example.anitrack.contracts.enums.MediaType mediaType);
}
