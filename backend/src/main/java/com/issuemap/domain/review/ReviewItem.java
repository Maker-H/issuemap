package com.issuemap.domain.review;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "review_item")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 32)
    private ReviewContentType contentType;

    @Column(name = "content_ref_id", nullable = false)
    private Long contentRefId;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(name = "axis_id")
    private Long axisId;

    @Column(name = "ai_draft_markdown", nullable = false, columnDefinition = "TEXT")
    private String aiDraftMarkdown;

    @Column(name = "ai_summary", length = 512)
    private String aiSummary;

    @Column(name = "ai_confidence_score", precision = 4, scale = 3)
    private BigDecimal aiConfidenceScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "flag_reasons", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> flagReasons = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReviewStatus status;

    @Column(name = "assigned_to")
    private Long assignedTo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (status == null) status = ReviewStatus.PENDING;
        if (flagReasons == null) flagReasons = new ArrayList<>();
    }
}
