package com.issuemap.application.review;

import com.issuemap.domain.essay.EssayBase;
import com.issuemap.domain.essay.EssayBaseStatus;
import com.issuemap.domain.essay.EssayUpdate;
import com.issuemap.domain.essay.EssayUpdateStatus;
import com.issuemap.domain.review.ReviewActionType;
import com.issuemap.domain.review.ReviewContentType;
import com.issuemap.domain.review.ReviewAction;
import com.issuemap.domain.review.ReviewItem;
import com.issuemap.domain.review.ReviewStatus;
import com.issuemap.infrastructure.persistence.EssayBaseRepository;
import com.issuemap.infrastructure.persistence.EssayUpdateRepository;
import com.issuemap.infrastructure.persistence.ReviewActionRepository;
import com.issuemap.infrastructure.persistence.ReviewItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewItemRepository reviewItems;
    private final ReviewActionRepository reviewActions;
    private final EssayUpdateRepository essayUpdates;
    private final EssayBaseRepository essayBases;

    @Transactional
    public Optional<ReviewItem> approve(Long reviewItemId, Long editorId, String note) {
        return reviewItems.findById(reviewItemId).map(item -> {
            applyContentPublish(item);
            item.setStatus(ReviewStatus.APPROVED);
            item.setResolvedAt(Instant.now());
            reviewItems.save(item);
            reviewActions.save(ReviewAction.builder()
                    .reviewItemId(item.getId())
                    .editorId(editorId)
                    .action(ReviewActionType.APPROVE)
                    .note(note)
                    .build());
            return item;
        });
    }

    @Transactional
    public Optional<ReviewItem> editAndApprove(Long reviewItemId, Long editorId, String newBody, String note) {
        return reviewItems.findById(reviewItemId).map(item -> {
            String oldBody = item.getAiDraftMarkdown();
            item.setAiDraftMarkdown(newBody);
            applyContentPublish(item);
            item.setStatus(ReviewStatus.EDITED_APPROVED);
            item.setResolvedAt(Instant.now());
            reviewItems.save(item);

            Map<String, Object> diff = new HashMap<>();
            diff.put("before", oldBody);
            diff.put("after", newBody);

            reviewActions.save(ReviewAction.builder()
                    .reviewItemId(item.getId())
                    .editorId(editorId)
                    .action(ReviewActionType.EDIT)
                    .note(note)
                    .diff(diff)
                    .build());
            return item;
        });
    }

    @Transactional
    public Optional<ReviewItem> reject(Long reviewItemId, Long editorId, String note) {
        return reviewItems.findById(reviewItemId).map(item -> {
            applyContentReject(item);
            item.setStatus(ReviewStatus.REJECTED);
            item.setResolvedAt(Instant.now());
            reviewItems.save(item);
            reviewActions.save(ReviewAction.builder()
                    .reviewItemId(item.getId())
                    .editorId(editorId)
                    .action(ReviewActionType.REJECT)
                    .note(note)
                    .build());
            return item;
        });
    }

    /**
     * Promote the backing content row to PUBLISHED state, using the
     * (possibly edited) markdown stored on the review item.
     */
    private void applyContentPublish(ReviewItem item) {
        if (item.getContentType() == ReviewContentType.UPDATE) {
            EssayUpdate u = essayUpdates.findById(item.getContentRefId())
                    .orElseThrow(() -> new IllegalStateException("Update not found"));
            u.setBodyMarkdown(item.getAiDraftMarkdown());
            u.setStatus(EssayUpdateStatus.PUBLISHED);
            u.setPublishedAt(Instant.now());
            essayUpdates.save(u);
        } else if (item.getContentType() == ReviewContentType.BASE_REWRITE) {
            EssayBase newBase = essayBases.findById(item.getContentRefId())
                    .orElseThrow(() -> new IllegalStateException("Base not found"));
            // Archive previous published base of same issue.
            essayBases.findFirstByIssueIdAndStatusOrderByVersionDesc(newBase.getIssueId(), EssayBaseStatus.PUBLISHED)
                    .ifPresent(prev -> {
                        prev.setStatus(EssayBaseStatus.ARCHIVED);
                        prev.setArchivedAt(Instant.now());
                        essayBases.save(prev);
                    });
            newBase.setStatus(EssayBaseStatus.PUBLISHED);
            newBase.setPublishedAt(Instant.now());
            essayBases.save(newBase);
        }
    }

    private void applyContentReject(ReviewItem item) {
        if (item.getContentType() == ReviewContentType.UPDATE) {
            essayUpdates.findById(item.getContentRefId()).ifPresent(u -> {
                u.setStatus(EssayUpdateStatus.REJECTED);
                essayUpdates.save(u);
            });
        } else if (item.getContentType() == ReviewContentType.BASE_REWRITE) {
            essayBases.findById(item.getContentRefId()).ifPresent(b -> {
                b.setStatus(EssayBaseStatus.ARCHIVED);
                b.setArchivedAt(Instant.now());
                essayBases.save(b);
            });
        }
    }
}
