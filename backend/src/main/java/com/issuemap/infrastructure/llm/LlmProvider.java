package com.issuemap.infrastructure.llm;

/**
 * Provider-agnostic LLM gateway.
 *
 * <p>Implementations wrap a specific vendor API (Claude, OpenAI, ...) and
 * expose a uniform synchronous completion call. All prompt construction,
 * cost accounting, and retry logic lives outside this interface.
 */
public interface LlmProvider {

    /** Short identifier used in config/logging, e.g. "claude", "openai". */
    String name();

    /** True if the provider is configured (API key present, enabled, etc.). */
    boolean isReady();

    /** Perform a single completion call. */
    LlmResponse complete(LlmRequest request);
}
