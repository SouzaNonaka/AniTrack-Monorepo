package com.example.anitrack.episode.entity;

import com.example.anitrack.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "episode_progress")
@Getter
@Setter
public class EpisodeProgress {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private Long externalMediaId;

    @Column(nullable = false)
    private Integer episodeNumber;

    @Column(nullable = false)
    private Instant watchedAt;
}
