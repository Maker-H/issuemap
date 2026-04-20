package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.review.ReviewAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewActionRepository extends JpaRepository<ReviewAction, Long> {
    List<ReviewAction> findByReviewItemIdOrderByCreatedAtAsc(Long reviewItemId);
}
