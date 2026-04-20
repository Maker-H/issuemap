package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.issue.Axis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AxisRepository extends JpaRepository<Axis, Long> {
    List<Axis> findByIssueIdOrderByOrderIndexAsc(Long issueId);
}
