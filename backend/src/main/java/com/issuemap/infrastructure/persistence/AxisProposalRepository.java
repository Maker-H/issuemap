package com.issuemap.infrastructure.persistence;

import com.issuemap.domain.issue.AxisProposal;
import com.issuemap.domain.issue.AxisProposalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AxisProposalRepository extends JpaRepository<AxisProposal, Long> {

    List<AxisProposal> findByIssueIdOrderByPriorityAscCreatedAtAsc(Long issueId);

    List<AxisProposal> findByIssueIdAndStatusOrderByPriorityAsc(Long issueId, AxisProposalStatus status);

    long countByIssueIdAndStatus(Long issueId, AxisProposalStatus status);
}
