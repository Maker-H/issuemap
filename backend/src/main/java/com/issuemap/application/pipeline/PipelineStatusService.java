package com.issuemap.application.pipeline;

import com.issuemap.domain.issue.AxisProposalStatus;
import com.issuemap.domain.issue.Issue;
import com.issuemap.domain.review.ReviewStatus;
import com.issuemap.infrastructure.persistence.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 이슈 하나의 파이프라인 진행 현황을 모아서 dto로 반환.
 * 프론트의 이슈 상세 어드민 페이지에서 타임라인으로 그린다.
 */
@Service
@RequiredArgsConstructor
public class PipelineStatusService {

    private final IssueRepository issueRepo;
    private final SourceRepository sourceRepo;
    private final RawArticleRepository articleRepo;
    private final AxisRepository axisRepo;
    private final AxisProposalRepository proposalRepo;
    private final ArticleIssueLinkRepository linkRepo;
    private final EssayBaseRepository essayRepo;
    private final ReviewItemRepository reviewRepo;

    @Transactional(readOnly = true)
    public PipelineStatusDto forIssue(Long issueId) {
        Issue issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new IllegalArgumentException("Issue not found: " + issueId));

        long activeSources = sourceRepo.findByIsActiveTrue().size();
        long totalArticles = articleRepo.count();

        long axisApproved = axisRepo.findByIssueIdOrderByOrderIndexAsc(issueId).size();
        long axisPending = proposalRepo.countByIssueIdAndStatus(issueId, AxisProposalStatus.PENDING);
        long axisRejected = proposalRepo.countByIssueIdAndStatus(issueId, AxisProposalStatus.REJECTED);
        Instant finalizedAt = issue.getAxesFinalizedAt();

        long linked = linkRepo.countByIssueId(issueId);

        Integer essayVersion = essayRepo.findFirstByIssueIdOrderByVersionDesc(issueId)
                .map(e -> e.getVersion())
                .orElse(null);
        String essayStatus = essayRepo.findFirstByIssueIdOrderByVersionDesc(issueId)
                .map(e -> e.getStatus().name())
                .orElse(null);

        long reviewPending = reviewRepo.countByIssueIdAndStatus(issueId, ReviewStatus.PENDING);

        // NOTE: Map.of()는 null value를 허용하지 않아서 axes_finalized_at / essay_version 등
        // 초기값이 null인 경우 NPE가 난다. nullable 필드가 있는 쪽은 HashMap으로 조립한다.
        Map<String, Object> sources = Map.of("activeCount", activeSources);

        Map<String, Object> articles = Map.of(
                "totalArticles", totalArticles,
                "linkedToIssue", linked
        );

        Map<String, Object> axes = new LinkedHashMap<>();
        axes.put("approvedCount", axisApproved);
        axes.put("pendingCount", axisPending);
        axes.put("rejectedCount", axisRejected);
        axes.put("finalizedAt", finalizedAt == null ? null : finalizedAt.toString());

        Map<String, Object> essayBase = new LinkedHashMap<>();
        essayBase.put("version", essayVersion);
        essayBase.put("status", essayStatus);

        Map<String, Object> review = Map.of("pendingCount", reviewPending);

        return new PipelineStatusDto(
                sources,
                articles,
                axes,
                essayBase,
                review,
                currentStage(issue, axisApproved, linked, essayVersion, reviewPending)
        );
    }

    /** Returns the key identifying the earliest uncompleted stage. */
    private String currentStage(Issue issue, long axisApproved, long linked,
                                Integer essayVersion, long reviewPending) {
        if (axisApproved == 0) return "AXIS_PROPOSAL";
        if (issue.getAxesFinalizedAt() == null) return "AXIS_FINALIZE";
        if (linked == 0) return "CLASSIFICATION";
        if (essayVersion == null) return "ESSAY_BASE";
        if (reviewPending > 0) return "REVIEW";
        return "LIVE";
    }
}
