package com.issuemap.web.admin;

import com.issuemap.application.pipeline.AxisProposalService;
import com.issuemap.domain.issue.Axis;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/axis-proposals")
@RequiredArgsConstructor
public class AdminAxisProposalController {

    private final AxisProposalService proposals;

    public record RejectRequest(String note) {}

    @PostMapping("/{id}/approve")
    public Axis approve(@PathVariable Long id,
                        @AuthenticationPrincipal Long editorId) {
        return proposals.approve(id, editorId);
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<?> reject(@PathVariable Long id,
                                    @AuthenticationPrincipal Long editorId,
                                    @RequestBody(required = false) RejectRequest req) {
        String note = (req == null) ? null : req.note();
        proposals.reject(id, editorId, note);
        return ResponseEntity.ok(Map.of("status", "rejected"));
    }
}
