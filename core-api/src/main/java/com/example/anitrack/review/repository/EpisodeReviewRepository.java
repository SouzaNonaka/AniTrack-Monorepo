package com.example.anitrack.review.repository;

import com.example.anitrack.review.entity.EpisodeReview;
import com.example.anitrack.ranking.dto.EpisodeRankingItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EpisodeReviewRepository extends JpaRepository<EpisodeReview, UUID> {
    Optional<EpisodeReview> findByUserIdAndExternalMediaIdAndEpisodeNumber(UUID userId, Long externalMediaId, Integer episodeNumber);
    Optional<EpisodeReview> findByIdAndUserId(UUID id, UUID userId);
    @EntityGraph(attributePaths = "user")
    Page<EpisodeReview> findByExternalMediaIdAndEpisodeNumber(Long externalMediaId, Integer episodeNumber, Pageable pageable);
    @EntityGraph(attributePaths = "user")
    Page<EpisodeReview> findByUserId(UUID userId, Pageable pageable);

    @Query("""
            select new com.example.anitrack.ranking.dto.EpisodeRankingItem(
                er.episodeNumber,
                avg(cast(er.score as double)),
                count(er.id)
            )
            from EpisodeReview er
            where er.externalMediaId = :externalMediaId
            group by er.episodeNumber
            order by avg(cast(er.score as double)) desc, count(er.id) desc
            """)
    List<EpisodeRankingItem> findTopEpisodesByMedia(@Param("externalMediaId") Long externalMediaId, Pageable pageable);
}
