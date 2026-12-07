package org.neidas.triage.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/**
 * AI settings. {@code ai.provider} picks one entry of {@code ai.providers}; each entry says where the
 * chat-completions API is, which model to use and whether it needs a key. Switching provider is a config change only.
 *
 * @param provider  name of the provider to use, from {@code AI_PROVIDER}
 * @param providers all configured providers by name
 */
@ConfigurationProperties(prefix = "ai")
public record AiProperties(String provider, Map<String, Provider> providers) {

    /**
     * @param url              chat-completions endpoint
     * @param apiKey           bearer token, may be empty for a local server
     * @param apiKeyRequired   if true and the key is empty, the service is not called at all
     * @param model            model name sent in each request
     * @param disableReasoning ask "thinking" models to answer directly (sends {@code reasoning_effort: none})
     */
    public record Provider(String url, String apiKey, boolean apiKeyRequired, String model, boolean disableReasoning) {

        boolean hasApiKey() {
            return apiKey != null && !apiKey.isBlank();
        }
    }

    /**
     * @return the settings of the chosen provider
     * @throws IllegalStateException if {@code ai.provider} names no configured provider, so the app does not start
     */
    public Provider selected() {
        Map<String, Provider> known = providers == null ? Map.of() : providers;
        Provider selected = known.get(provider);
        if (selected == null) {
            throw new IllegalStateException("Unknown AI_PROVIDER '" + provider + "'. Known: " + known.keySet());
        }
        return selected;
    }
}
