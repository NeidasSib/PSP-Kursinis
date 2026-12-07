package org.neidas.triage.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Calls an OpenAI-style chat-completions API: Hugging Face Inference Providers or a local LM Studio server,
 * chosen with {@code AI_PROVIDER}. Rule 6: 5 s to connect, 30 s to answer; any failure becomes an empty result.
 */
@Slf4j
@Component
public class ChatCompletionsClient implements AiClient {

    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    static final Duration READ_TIMEOUT = Duration.ofSeconds(30);
    private static final int MAX_TOKENS = 300;
    private static final String NO_REASONING = "none";

    private final AiProperties.Provider provider;
    private final RestClient restClient;

    /**
     * @param properties AI settings; the provider named by {@code ai.provider} is used
     * @throws IllegalStateException if the provider is unknown
     */
    public ChatCompletionsClient(AiProperties properties) {
        this.provider = properties.selected();
        this.restClient = RestClient.builder()
                .baseUrl(provider.url())
                .requestFactory(requestFactoryWithTimeouts())
                .build();
        log.info("AI provider '{}': model {} at {}", properties.provider(), provider.model(), provider.url());
    }

    /**
     * Java's HttpClient closes a connection after a timeout, so a late answer can never be read by the next call.
     * HTTP/1.1 is forced because the HTTP/2 upgrade over plain HTTP broke calls to a local server.
     */
    private static JdkClientHttpRequestFactory requestFactoryWithTimeouts() {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(READ_TIMEOUT);
        return requestFactory;
    }

    @Override
    public Optional<String> complete(String prompt) {
        if (provider.apiKeyRequired() && !provider.hasApiKey()) {
            log.warn("No API key is set for the AI provider, the AI service cannot be called");
            return Optional.empty();
        }
        try {
            ChatResponse response = restClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> {
                        if (provider.hasApiKey()) {
                            headers.setBearerAuth(provider.apiKey());
                        }
                    })
                    .body(requestFor(prompt))
                    .retrieve()
                    .body(ChatResponse.class);
            return firstAnswer(response);
        } catch (RuntimeException e) {
            log.warn("AI service call failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private ChatRequest requestFor(String prompt) {
        return new ChatRequest(provider.model(), List.of(new Message("user", prompt)), MAX_TOKENS,
                provider.disableReasoning() ? NO_REASONING : null);
    }

    private static Optional<String> firstAnswer(ChatResponse response) {
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            return Optional.empty();
        }
        Message message = response.choices().getFirst().message();
        return message == null ? Optional.empty() : Optional.ofNullable(message.content());
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record ChatRequest(String model, List<Message> messages,
                       @JsonProperty("max_tokens") int maxTokens,
                       @JsonProperty("reasoning_effort") String reasoningEffort) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatResponse(List<Choice> choices) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String role, String content) {
    }
}
