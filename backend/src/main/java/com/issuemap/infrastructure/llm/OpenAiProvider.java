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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * OpenAI provider (Chat Completions API).
 */
@Slf4j
public class OpenAiProvider implements LlmProvider {

    public static final String PROVIDER_NAME = "openai";

    private final LlmProperties.ProviderConfig config;
    private final WebClient webClient;

    public OpenAiProvider(LlmProperties.ProviderConfig config, WebClient.Builder builder, Duration timeout) {
        this.config = config;
        this.webClient = builder
                .baseUrl(config.getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION,
                        "Bearer " + (config.getApiKey() == null ? "" : config.getApiKey()))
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
            throw new IllegalStateException("OpenAI provider not configured");
        }

        String model = StringUtils.hasText(request.getModel()) ? request.getModel() : config.getDefaultModel();

        List<Map<String, String>> messages = new ArrayList<>();
        if (StringUtils.hasText(request.getSystemPrompt())) {
            messages.add(Map.of("role", "system", "content", request.getSystemPrompt()));
        }
        messages.add(Map.of("role", "user", "content", request.getUserPrompt()));

        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", request.getMaxTokens() == null ? 2048 : request.getMaxTokens(),
                "temperature", request.getTemperature() == null ? 0.3 : request.getTemperature(),
                "messages", messages
        );

        long started = System.currentTimeMillis();
        JsonNode resp;
        try {
            resp = webClient.post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, r -> r.bodyToMono(String.class)
                            .map(msg -> new WebClientResponseException(
                                    r.statusCode().value(), "OpenAI error: " + msg, null, null, null)))
                    .bodyToMono(JsonNode.class)
                    .block();
        } catch (Exception e) {
            log.error("OpenAI call failed task={} model={}", request.getTask(), model, e);
            throw new LlmException("OpenAI call failed: " + e.getMessage(), e);
        }
        int latency = (int) (System.currentTimeMillis() - started);

        String text = "";
        if (resp != null && resp.has("choices") && resp.get("choices").size() > 0) {
            JsonNode msg = resp.get("choices").get(0).get("message");
            if (msg != null && msg.has("content")) text = msg.get("content").asText();
        }

        Integer in = null, out = null, tot = null;
        if (resp != null && resp.has("usage")) {
            JsonNode u = resp.get("usage");
            if (u.has("prompt_tokens"))     in  = u.get("prompt_tokens").asInt();
            if (u.has("completion_tokens")) out = u.get("completion_tokens").asInt();
            if (u.has("total_tokens"))      tot = u.get("total_tokens").asInt();
        }

        return LlmResponse.builder()
                .content(text)
                .provider(PROVIDER_NAME)
                .model(model)
                .promptTokens(in)
                .completionTokens(out)
                .totalTokens(tot)
                .latencyMs(latency)
                .providerResponseId(resp != null && resp.has("id") ? resp.get("id").asText() : null)
                .build();
    }
}
