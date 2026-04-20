package com.issuemap.web.admin;

import com.issuemap.domain.issue.Axis;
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

@RestController
@RequestMapping("/api/admin/issues")
@RequiredArgsConstructor
public class AdminIssueController {

    private final IssueRepository issues;
    private final AxisRepository axes;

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

    // Axes nested under issue --------------------------------------------

    @GetMapping("/{id}/axes")
    public List<Axis> listAxes(@PathVariable Long id) {
        return axes.findByIssueIdOrderByOrderIndexAsc(id);
    }

    @PostMapping("/{id}/axes")
    @Transactional
    public Axis addAxis(@PathVariable Long id, @Valid @RequestBody AxisRequest req) {
        return axes.save(Axis.builder()
                .issueId(id)
                .name(req.name())
                .description(req.description())
                .orderIndex(req.orderIndex() == null ? 0 : req.orderIndex())
                .build());
    }

    // Generation triggers (stubs for now) --------------------------------

    @PostMapping("/{id}/trigger-base-rewrite")
    public ResponseEntity<?> triggerBaseRewrite(@PathVariable Long id) {
        // TODO: enqueue async job → BaseRewriteService
        return ResponseEntity.accepted().body("queued");
    }

    @PostMapping("/{id}/trigger-update-scan")
    public ResponseEntity<?> triggerUpdateScan(@PathVariable Long id) {
        // TODO: enqueue async job → UpdateDetectionService
        return ResponseEntity.accepted().body("queued");
    }
}
