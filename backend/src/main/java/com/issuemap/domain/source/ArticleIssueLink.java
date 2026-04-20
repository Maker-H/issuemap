package com.issuemap.domain.source;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "article_issue_link",
        uniqueConstraints = @UniqueConstraint(columnNames = {"raw_article_id", "issue_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArticleIssueLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "raw_article_id", nullable = false)
    private Long rawArticleId;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(name = "relevance_score", nullable = false, precision = 4, scale = 3)
    private BigDecimal relevanceScore;

    @Column(name = "classified_at", nullable = false)
    private Instant classifiedAt;

    @Column(name = "classifier_version", length = 64)
    private String classifierVersion;

    @PrePersist
    void onCreate() {
        if (classifiedAt == null) classifiedAt = Instant.now();
    }
}
