package com.issuemap.web.admin;

import com.issuemap.application.pipeline.AxisProposalService;
import com.issuemap.application.pipeline.PipelineStatusDto;
import com.issuemap.application.pipeline.PipelineStatusService;
import com.issuemap.domain.issue.Axis;
import com.issuemap.domain.issue.AxisProposal;
import com.issuemap.domain.issue.Issue;
import com.issuemap.domain.issue.IssueStatus;
import com.issuemap.infrastructure.persistence.AxisRepository;
import com.issuemap.infrastructure.persistence.IssueRepository;
import com.issuemap.web.admin.dto.AxisRequest;
import com.issuemap.web.admin.dto.IssueRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/issues")
@RequiredArgsConstructor
public class AdminIssueController {

    private final IssueRepository issues;
    private final AxisRepository axes;
    private final AxisProposalService proposals;
    private final PipelineStatusService pipeline;

    @GetMapping
    public List<Issue> list() {
        return issues.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Issue> get(@PathVariable Long id) {
        return issues.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Transactional
    public Issue create(@Valid @RequestBody IssueRequest req) {
        Issue i = Issue.builder()
                .slug(req.slug())
                .title(req.title())
                .description(req.description())
                .status(IssueStatus.ACTIVE)
                .build();
        return issues.save(i);
    }

    @PatchMapping("/{id}")
    @Transactional
    public ResponseEntity<Issue> update(@PathVariable Long id, @Valid @RequestBody IssueRequest req) {
        return issues.findById(id).map(i -> {
            i.setSlug(req.slug());
            i.setTitle(req.title());
            i.setDescription(req.description());
            return ResponseEntity.ok(issues.save(i));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!issues.existsById(id)) return ResponseEntity.notFound().build();
        issues.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // Axes ---------------------------------------------------------------

    @GetMapping("/{id}/axes")
    public List<Axis> listAxes(@PathVariable Long id) {
        return axes.findByIssueIdOrderByOrderIndexAsc(id);
    }

    /** Manually add an axis (outside the AI-proposal flow). */
    @PostMapping("/{id}/axes")
    public Axis addAxis(@PathVariable Long id, @Valid @RequestBody AxisRequest req) {
        return proposals.addManualAxis(id, req.name(), req.description());
    }

    // Axis proposals -----------------------------------------------------

    /** Trigger an AI run: LLM proposes 3~6 axes for this issue. */
    @PostMapping("/{id}/axis-proposals/run")
    public List<AxisProposal> runProposal(@PathVariable Long id) {
        return proposals.propose(id);
    }

    @GetMapping("/{id}/axis-proposals")
    public List<AxisProposal> listProposals(@PathVariable Long id) {
        return proposals.list(id);
    }

    /** Lock axes for this issue — from here downstream pipeline can run. */
    @PostMapping("/{id}/axes/finalize")
    public Issue finalizeAxes(@PathVariable Long id) {
        return proposals.finalizeAxes(id);
    }

    @PostMapping("/{id}/axes/unlock")
    public Issue unlockAxes(@PathVariable Long id) {
        return proposals.unlockAxes(id);
    }

    // Pipeline status ----------------------------------------------------

    @GetMapping("/{id}/pipeline-status")
    public PipelineStatusDto pipelineStatus(@PathVariable Long id) {
        return pipeline.forIssue(id);
    }

    // Generation triggers (stubs for now) -------------------------------

    @PostMapping("/{id}/trigger-base-rewrite")
    public ResponseEntity<?> triggerBaseRewrite(@PathVariable Long id) {
        Issue i = issues.findById(id).orElse(null);
        if (i == null) return ResponseEntity.notFound().build();
        if (i.getAxesFinalizedAt() == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "axes_not_finalized",
                           "message", "축을 먼저 확정해야 합니다 (/axes/finalize)"));
        }
        return ResponseEntity.accepted().body(Map.of("status", "queued"));
    }

    @PostMapping("/{id}/trigger-update-scan")
    public ResponseEntity<?> triggerUpdateScan(@PathVariable Long id) {
        Issue i = issues.findById(id).orElse(null);
        if (i == null) return ResponseEntity.notFound().build();
        if (i.getAxesFinalizedAt() == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "axes_not_finalized",
                           "message", "축을 먼저 확정해야 합니다 (/axes/finalize)"));
        }
        return ResponseEntity.accepted().body(Map.of("status", "queued"));
    }
}
