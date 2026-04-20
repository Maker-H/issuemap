package com.issuemap.infrastructure.llm;

import com.issuemap.domain.llm.LlmGenerationLog;
import com.issuemap.infrastructure.persistence.LlmGenerationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Chooses a provider for each call based on config + task-routing rules,
 * records a {@link LlmGenerationLog} row for every attempt (success or failure).
 *
 * <p>Fallback: if the preferred provider is not ready (missing API key, disabled),
 * the other enabled provider is tried.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LlmRouter {

    private final LlmProperties properties;
    private final List<LlmProvider> providers;
    private final LlmGenerationLogRepository logRepo;

    private Map<String, LlmProvider> byName;

    public LlmResponse complete(LlmRequest request) {
        return complete(request, null);
    }

    public LlmResponse complete(LlmRequest request, Long reviewItemId) {
        LlmProvider provider = choose(request.getTask());
        if (provider == null) {
            throw new LlmException("No enabled LLM provider available");
        }

        LlmGenerationLog logRow = LlmGenerationLog.builder()
                .provider(provider.name())
                .model("")              // filled after call
                .task(request.getTask() == null ? "unknown" : request.getTask())
                .reviewItemId(reviewItemId)
                .succeeded(true)
                .metadata(new HashMap<>())
                .build();

        try {
            LlmResponse resp = provider.complete(request);
            logRow.setModel(resp.getModel());
            logRow.setPromptTokens(resp.getPromptTokens());
            logRow.setCompletionTokens(resp.getCompletionTokens());
            logRow.setTotalTokens(resp.getTotalTokens());
            logRow.setLatencyMs(resp.getLatencyMs());
            logRepo.save(logRow);
            return resp;
        } catch (Exception e) {
            logRow.setSucceeded(false);
            logRow.setErrorMessage(e.getMessage());
            logRepo.save(logRow);
            throw (e instanceof LlmException) ? (LlmException) e : new LlmException(e.getMessage(), e);
        }
    }

    /** Task-routed provider with fallback to any ready provider. */
    private LlmProvider choose(String task) {
        ensureIndex();
        String preferred = task != null ? properties.getTaskRouting().get(task) : null;
        if (preferred == null) preferred = properties.getDefaultProvider();

        LlmProvider p = byName.get(preferred);
        if (p != null && p.isReady()) return p;

        // fallback
        for (LlmProvider alt : providers) {
            if (alt.isReady()) {
                log.warn("Preferred provider '{}' not ready for task '{}'; falling back to '{}'",
                        preferred, task, alt.name());
                return alt;
            }
        }
        return null;
    }

    private synchronized void ensureIndex() {
        if (byName == null) {
            byName = new HashMap<>();
            for (LlmProvider p : providers) byName.put(p.name(), p);
        }
    }
}
