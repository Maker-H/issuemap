package com.issuemap.infrastructure.llm;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class LlmResponse {
    String content;
    String provider;
    String model;
    Integer promptTokens;
    Integer completionTokens;
    Integer totalTokens;
    Integer latencyMs;

    /** Provider-specific raw response id for audit. */
    String providerResponseId;
}
