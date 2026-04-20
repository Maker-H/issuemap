package com.issuemap.infrastructure.llm;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Anthropic Claude provider.
 *
 * <p>Uses Messages API (v1/messages). Input/output format: Anthropic 2023-06-01.
 */
@Slf4j
public class ClaudeProvider implements LlmProvider {

    public static final String PROVIDER_NAME = "claude";

    private final LlmProperties.ProviderConfig config;
    private final WebClient webClient;

    public ClaudeProvider(LlmProperties.ProviderConfig config, WebClient.Builder builder, Duration timeout) {
        this.config = config;
        this.webClient = builder
                .baseUrl(config.getBaseUrl())
                .defaultHeader("x-api-key", config.getApiKey() == null ? "" : config.getApiKey())
                .defaultHeader("anthropic-version",
                        config.getAnthropicVersion() == null ? "2023-06-01" : config.getAnthropicVersion())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public String name() {
        return PROVIDER_NAME;
    }

    @Override
    public boolean isReady() {
        return config.isEnabled() && StringUtils.hasText(config.getApiKey());
    }

    @Override
    public LlmResponse complete(LlmRequest request) {
        if (!isReady()) {
            throw new IllegalStateException("Claude provider not configured");
        }

        String model = StringUtils.hasText(request.getModel()) ? request.getModel() : config.getDefaultModel();
        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", request.getMaxTokens() == null ? 2048 : request.getMaxTokens(),
                "temperature", request.getTemperature() == null ? 0.3 : request.getTemperature(),
                "system", request.getSystemPrompt() == null ? "" : request.getSystemPrompt(),
                "messages", List.of(Map.of(
                        "role", "user",
                        "content", request.getUserPrompt()
                ))
        );

        long started = System.currentTimeMillis();
        JsonNode resp;
        try {
            resp = webClient.post()
                    .uri("/messages")
                    .bodyValue(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, r -> r.bodyToMono(String.class)
                            .map(msg -> new WebClientResponseException(
                                    r.statusCode().value(), "Claude error: " + msg, null, null, null)))
                    .bodyToMono(JsonNode.class)
                    .block();
        } catch (Exception e) {
            log.error("Claude call failed task={} model={}", request.getTask(), model, e);
            throw new LlmException("Claude call failed: " + e.getMessage(), e);
        }
        int latency = (int) (System.currentTimeMillis() - started);

        String text = "";
        if (resp != null && resp.has("content") && resp.get("content").isArray() && resp.get("content").size() > 0) {
            JsonNode first = resp.get("content").get(0);
            if (first.has("text")) {
                text = first.get("text").asText();
            }
        }

        Integer inTokens = null, outTokens = null;
        if (resp != null && resp.has("usage")) {
            JsonNode u = resp.get("usage");
            if (u.has("input_tokens"))  inTokens  = u.get("input_tokens").asInt();
            if (u.has("output_tokens")) outTokens = u.get("output_tokens").asInt();
        }
        Integer total = (inTokens != null && outTokens != null) ? inTokens + outTokens : null;

        return LlmResponse.builder()
                .content(text)
                .provider(PROVIDER_NAME)
                .model(model)
                .promptTokens(inTokens)
                .completionTokens(outTokens)
                .totalTokens(total)
                .latencyMs(latency)
                .providerResponseId(resp != null && resp.has("id") ? resp.get("id").asText() : null)
                .build();
    }
}
