package com.issuemap.application.generation;

import com.issuemap.infrastructure.llm.LlmRequest;
import com.issuemap.infrastructure.llm.LlmRouter;
import com.issuemap.infrastructure.persistence.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Decides whether recent articles represent a "new development" that warrants an
 * update snippet appended below an existing {@code essay_base_section}.
 *
 * <p>Outline (TODO for MVP):
 * <ol>
 *   <li>Load current PUBLISHED {@code essay_base} sections for the issue.</li>
 *   <li>Load {@code article_issue_link} rows classified since the last update.</li>
 *   <li>Call LLM with per-section summaries + new articles, asking whether any
 *       section has a material new development — if yes, produce a draft update
 *       with footnoted citations.</li>
 *   <li>Parse response, build {@code essay_update} (DRAFT) + {@code citation} rows,
 *       enqueue a {@code review_item} with flag heuristics.</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UpdateDetectionService {

    private static final String TASK = "update-draft";

    private final LlmRouter llm;
    private final IssueRepository issues;
    private final ArticleIssueLinkRepository links;
    private final EssayBaseRepository essayBases;
    private final EssayBaseSectionRepository sections;
    private final ReviewItemRepository reviewItems;

    @Transactional
    public int scanIssue(Long issueId) {
        // TODO: full implementation. Placeholder returns 0.
        log.info("UpdateDetectionService.scanIssue({}) — not yet implemented", issueId);
        return 0;
    }

    /** Illustrative call shape; real impl will bind section context + new articles. */
    LlmRequest buildRequest(String issueTitle, String sectionSummariesBlob, String newArticlesBlob) {
        String system = """
                You are an editor maintaining a living analytical essay on a news issue.
                For each section below, decide: does any new article contain a *material new development*
                that changes or extends what the section says?
                If yes, write a 2-4 sentence update in Korean, with every claim followed by [^n] footnotes.
                After the body, list footnotes in `[^n]: raw_article_id=X quote="..."` form.
                Return JSON: {"updates":[{"sectionId":..., "summary":"...", "bodyMarkdown":"...","confidence":0.0-1.0}]}
                """;
        String user = """
                ISSUE: %s

                CURRENT SECTIONS:
                %s

                NEW ARTICLES (since last scan):
                %s
                """.formatted(issueTitle, sectionSummariesBlob, newArticlesBlob);

        return LlmRequest.builder()
                .task(TASK)
                .systemPrompt(system)
                .userPrompt(user)
                .maxTokens(2048)
                .temperature(0.2)
                .build();
    }
}
