package com.issuemap.application.classification;

import com.issuemap.infrastructure.llm.LlmRequest;
import com.issuemap.infrastructure.llm.LlmResponse;
import com.issuemap.infrastructure.llm.LlmRouter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Classifies a raw article into one of the active issues with a relevance score.
 *
 * <p>TODO for MVP:
 *   - Query all ACTIVE issues + their axes' descriptions
 *   - Build prompt from {@code prompts/classify.txt} with article + candidate issues
 *   - Parse JSON: [{issueSlug, score}, ...]
 *   - Persist {@code article_issue_link} rows for scores >= threshold (e.g. 0.6)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClassificationService {

    private static final String TASK = "classify";

    private final LlmRouter llm;

    public LlmResponse classifyStub(String articleTitle, String articleBody, String candidateIssuesBlob) {
        String userPrompt = """
                ARTICLE:
                title: %s
                body:
                %s

                CANDIDATE ISSUES:
                %s

                Return JSON array of {"issueSlug":..., "score": 0.00-1.00} with brief reason.
                """.formatted(articleTitle, articleBody, candidateIssuesBlob);

        return llm.complete(LlmRequest.builder()
                .task(TASK)
                .systemPrompt("You classify news articles into known issue buckets with a calibrated relevance score.")
                .userPrompt(userPrompt)
                .maxTokens(512)
                .temperature(0.0)
                .build());
    }
}
