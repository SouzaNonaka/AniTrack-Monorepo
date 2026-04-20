package com.example.anitrack.review.entity;

import com.example.anitrack.user.entity.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "episode_reviews")
@Getter
@Setter
public class EpisodeReview {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private Long externalMediaId;

    @Column(nullable = false)
    private Integer episodeNumber;

    @Min(1)
    @Max(10)
    @Column(nullable = false)
    private Short score;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}
