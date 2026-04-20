package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.review.ReviewContentType;
import com.issuemap.domain.review.ReviewItem;
import com.issuemap.domain.review.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewItemRepository extends JpaRepository<ReviewItem, Long> {
    List<ReviewItem> findByStatusOrderByCreatedAtAsc(ReviewStatus status);
    List<ReviewItem> findByStatusAndContentTypeOrderByCreatedAtAsc(ReviewStatus status, ReviewContentType type);
    long countByStatus(ReviewStatus status);
    long countByIssueIdAndStatus(Long issueId, ReviewStatus status);
}
