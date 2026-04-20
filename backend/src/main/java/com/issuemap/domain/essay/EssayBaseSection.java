package com.issuemap.domain.essay;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "essay_base_section",
        uniqueConstraints = @UniqueConstraint(columnNames = {"essay_base_id", "axis_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EssayBaseSection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "essay_base_id", nullable = false)
    private Long essayBaseId;

    @Column(name = "axis_id", nullable = false)
    private Long axisId;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "body_markdown", nullable = false, columnDefinition = "TEXT")
    private String bodyMarkdown;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (orderIndex == null) orderIndex = 0;
    }
}
