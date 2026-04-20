package com.issuemap.domain.essay;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "essay_update")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EssayUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "essay_base_section_id", nullable = false)
    private Long essayBaseSectionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EssayUpdateStatus status;

    @Column(name = "summary_text", nullable = false, length = 512)
    private String summaryText;

    @Column(name = "body_markdown", nullable = false, columnDefinition = "TEXT")
    private String bodyMarkdown;

    @Column(name = "event_at")
    private Instant eventAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (status == null) status = EssayUpdateStatus.DRAFT;
    }
}
