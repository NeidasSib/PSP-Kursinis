package org.neidas.triage.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Calls the Hugging Face chat completions API. Rule 6: 5 s to connect, 30 s to answer. */
@Slf4j
@Component
public class HuggingFaceClient implements AiClient {

    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    static final Duration READ_TIMEOUT = Duration.ofSeconds(30);
    private static final int MAX_TOKENS = 300;

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public HuggingFaceClient(@Value("${huggingface.api.url}") String apiUrl,
                             @Value("${huggingface.api.key}") String apiKey,
                             @Value("${huggingface.model}") String model) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.restClient = RestClient.builder().baseUrl(apiUrl).requestFactory(requestFactory).build();
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public Optional<String> complete(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("HF_API_KEY is not set, the AI service cannot be called");
            return Optional.empty();
        }
        try {
            ChatResponse response = restClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .body(Map.of(
                            "model", model,
                            "messages", List.of(Map.of("role", "user", "content", prompt)),
                            "max_tokens", MAX_TOKENS))
                    .retrieve()
                    .body(ChatResponse.class);
            return firstMessage(response);
        } catch (RuntimeException e) {
            log.warn("AI service call failed: {}", e.getMessage());
            return Optional.empty();
        }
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
