package com.issuemap.domain.source;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "source")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Source {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SourceType type;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String url;

    @Column(name = "external_ref")
    private String externalRef;

    @Column(name = "credibility_tier", nullable = false, length = 2)
    private String credibilityTier;   // 'S' / 'A' / 'B'

    @Column(nullable = false, length = 8)
    private String language;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "last_crawled_at")
    private Instant lastCrawledAt;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (isActive == null) isActive = true;
        if (language == null) language = "ko";
        if (credibilityTier == null) credibilityTier = "B";
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
