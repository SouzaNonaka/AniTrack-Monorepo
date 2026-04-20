package com.example.anitrack.follow.entity;

import com.example.anitrack.contracts.enums.FollowStatus;
import com.example.anitrack.contracts.enums.MediaType;
import com.example.anitrack.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "followed_media")
@Getter
@Setter
@NoArgsConstructor
public class FollowedMedia {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private Long externalMediaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MediaType mediaType;

    @Enumerated(EnumType.STRING)
    @Column(name = "follow_status", nullable = false)
    private FollowStatus followStatus;

    @Column(nullable = false)
    private boolean active = true;

    private String titleSnapshot;
    private String coverImageUrlSnapshot;
    private Integer lastKnownEpisode;
    private Integer lastKnownChapter;
    private Instant lastCheckedAt;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}
