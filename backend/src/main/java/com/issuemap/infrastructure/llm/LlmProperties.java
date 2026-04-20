package com.issuemap.infrastructure.llm;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

    private String defaultProvider = "claude";
    private int requestTimeoutSeconds = 120;
    private Map<String, ProviderConfig> providers = new HashMap<>();
    private Map<String, String> taskRouting = new HashMap<>();

    @Getter
    @Setter
    public static class ProviderConfig {
        private boolean enabled = true;
        private String apiKey;
        private String baseUrl;
        private String defaultModel;
        private String anthropicVersion;   // Claude only
    }
}
