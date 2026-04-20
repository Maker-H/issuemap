package com.issuemap.web.admin;

import com.issuemap.application.review.ReviewService;
import com.issuemap.domain.review.ReviewContentType;
import com.issuemap.domain.review.ReviewItem;
import com.issuemap.domain.review.ReviewStatus;
import com.issuemap.infrastructure.persistence.ReviewItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/review-items")
@RequiredArgsConstructor
public class AdminReviewController {

    private final ReviewItemRepository reviewItems;
    private final ReviewService reviewService;

    @GetMapping
    public List<ReviewItem> queue(
            @RequestParam(required = false, defaultValue = "PENDING") ReviewStatus status,
            @RequestParam(required = false) ReviewContentType contentType
    ) {
        return contentType == null
                ? reviewItems.findByStatusOrderByCreatedAtAsc(status)
                : reviewItems.findByStatusAndContentTypeOrderByCreatedAtAsc(status, contentType);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReviewItem> get(@PathVariable Long id) {
        return reviewItems.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    public record ApproveRequest(String note) {}
    public record EditRequest(String bodyMarkdown, String note) {}
    public record RejectRequest(String note) {}

    @PostMapping("/{id}/approve")
    public ResponseEntity<?> approve(@PathVariable Long id,
                                     @AuthenticationPrincipal Long editorId,
                                     @RequestBody(required = false) ApproveRequest req) {
        return reviewService.approve(id, editorId, req != null ? req.note() : null)
                .<ResponseEntity<?>>map(r -> ResponseEntity.ok(Map.of("ok", true)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/edit")
    public ResponseEntity<?> edit(@PathVariable Long id,
                                  @AuthenticationPrincipal Long editorId,
                                  @RequestBody EditRequest req) {
        return reviewService.editAndApprove(id, editorId, req.bodyMarkdown(), req.note())
                .<ResponseEntity<?>>map(r -> ResponseEntity.ok(Map.of("ok", true)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<?> reject(@PathVariable Long id,
                                    @AuthenticationPrincipal Long editorId,
                                    @RequestBody RejectRequest req) {
        return reviewService.reject(id, editorId, req.note())
                .<ResponseEntity<?>>map(r -> ResponseEntity.ok(Map.of("ok", true)))
                .orElse(ResponseEntity.notFound().build());
    }
}
