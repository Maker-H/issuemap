package com.issuemap.application.generation;

import com.issuemap.infrastructure.llm.LlmRouter;
import com.issuemap.infrastructure.persistence.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Produces a new draft {@code essay_base} version that re-writes the living essay
 * from scratch, absorbing recent updates into the main narrative.
 *
 * <p>TODO MVP steps:
 * <ol>
 *   <li>Load current PUBLISHED essay_base + its sections + citations.</li>
 *   <li>Load all PUBLISHED essay_updates since a cutoff (e.g. 4 weeks).</li>
 *   <li>Load high-relevance article_issue_link rows in the window.</li>
 *   <li>Prompt the LLM per-axis to rewrite the section in flowing prose with footnotes.</li>
 *   <li>Create a new essay_base (DRAFT) + sections + citations.</li>
 *   <li>Enqueue a BASE_REWRITE review_item.</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BaseRewriteService {

    private final LlmRouter llm;
    private final IssueRepository issues;
    private final AxisRepository axes;
    private final EssayBaseRepository essayBases;
    private final EssayBaseSectionRepository sections;
    private final EssayUpdateRepository updates;
    private final ReviewItemRepository reviewItems;

    @Transactional
    public Long triggerRewrite(Long issueId) {
        log.info("BaseRewriteService.triggerRewrite({}) — not yet implemented", issueId);
        // Return draft essay_base id once implemented.
        return null;
    }
}
