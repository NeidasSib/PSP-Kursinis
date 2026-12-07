package org.neidas.triage.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Calls an OpenAI-style chat-completions API: Hugging Face Inference Providers or a local LM Studio server,
 * chosen with AI_PROVIDER. Rule 6: 5 s to connect, 30 s to answer; any failure becomes an empty result.
 */
@Slf4j
@Component
@EnableConfigurationProperties(AiProperties.class)
public class ChatCompletionsClient implements AiClient {

    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    static final Duration READ_TIMEOUT = Duration.ofSeconds(30);
    private static final int MAX_TOKENS = 300;

    private final AiProperties.Provider provider;
    private final RestClient restClient;

    public ChatCompletionsClient(AiProperties properties) {
        this.provider = properties.selected();
        // Java's HttpClient drops a connection after a timeout, so a late answer can never be read by the next call.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.restClient = RestClient.builder().baseUrl(provider.url()).requestFactory(requestFactory).build();
        log.info("AI provider '{}': model {} at {}", properties.provider(), provider.model(), provider.url());
    }

    @Override
    public Optional<String> complete(String prompt) {
        boolean hasKey = provider.apiKey() != null && !provider.apiKey().isBlank();
        if (provider.apiKeyRequired() && !hasKey) {
            log.warn("No API key is set for the AI provider, the AI service cannot be called");
            return Optional.empty();
        }
        try {
            ChatResponse response = restClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> {
                        if (hasKey) headers.setBearerAuth(provider.apiKey());
                    })
                    .body(requestBody(prompt))
                    .retrieve()
                    .body(ChatResponse.class);
            return firstMessage(response);
        } catch (RuntimeException e) {
            log.warn("AI service call failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    Map<String, Object> requestBody(String prompt) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", provider.model());
        body.put("messages", List.of(Map.of("role", "user", "content", prompt)));
        body.put("max_tokens", MAX_TOKENS);
        if (provider.disableReasoning()) {
            body.put("reasoning_effort", "none");
        }
        return body;
    }

    private static Optional<String> firstMessage(ChatResponse response) {
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            return Optional.empty();
        }
        Message message = response.choices().getFirst().message();
        return message == null ? Optional.empty() : Optional.ofNullable(message.content());
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatResponse(List<Choice> choices) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String content) {
    }
}
