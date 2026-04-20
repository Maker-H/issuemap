package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.essay.EssayBase;
import com.issuemap.domain.essay.EssayBaseStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EssayBaseRepository extends JpaRepository<EssayBase, Long> {
    Optional<EssayBase> findFirstByIssueIdAndStatusOrderByVersionDesc(Long issueId, EssayBaseStatus status);
    Optional<EssayBase> findFirstByIssueIdOrderByVersionDesc(Long issueId);
}
