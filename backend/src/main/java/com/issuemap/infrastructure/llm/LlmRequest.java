package com.issuemap.infrastructure.llm;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class LlmRequest {
    /** System prompt (role guidance, constraints). Optional. */
    String systemPrompt;

    /** Main user prompt. Required. */
    String userPrompt;

    /** Optional specific model override; otherwise provider uses its default. */
    String model;

    @Builder.Default
    Integer maxTokens = 2048;

    @Builder.Default
    Double temperature = 0.3;

    /**
     * Logical task label (classify, update-draft, base-rewrite, ...).
     * Used for logging and routing; not passed to the LLM.
     */
    String task;
}
