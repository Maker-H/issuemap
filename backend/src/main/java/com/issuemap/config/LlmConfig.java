package com.issuemap.config;

import com.issuemap.infrastructure.llm.ClaudeProvider;
import com.issuemap.infrastructure.llm.LlmProperties;
import com.issuemap.infrastructure.llm.LlmProvider;
import com.issuemap.infrastructure.llm.OpenAiProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableConfigurationProperties(LlmProperties.class)
public class LlmConfig {

    @Bean
    public WebClient.Builder llmWebClientBuilder() {
        return WebClient.builder();
    }

    @Bean
    public List<LlmProvider> llmProviders(LlmProperties props, WebClient.Builder builder) {
        Duration timeout = Duration.ofSeconds(props.getRequestTimeoutSeconds());
        List<LlmProvider> list = new ArrayList<>();

        LlmProperties.ProviderConfig claude = props.getProviders().get("claude");
        if (claude != null && claude.isEnabled()) {
            list.add(new ClaudeProvider(claude, builder, timeout));
        }
        LlmProperties.ProviderConfig openai = props.getProviders().get("openai");
        if (openai != null && openai.isEnabled()) {
            list.add(new OpenAiProvider(openai, builder, timeout));
        }
        return list;
    }
}
