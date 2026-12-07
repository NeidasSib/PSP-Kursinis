package org.neidas.triage.ai;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The same client works with both providers; only the configuration differs. */
class ChatCompletionsClientTest {

    private static final WireMockServer server = new WireMockServer(options().dynamicPort());
    private static final String ANSWER = "{\"choices\": [{\"message\": {\"content\": \"TICKET\"}}]}";

    @BeforeAll
    static void start() {
        server.start();
    }

    @AfterAll
    static void stop() {
        server.stop();
    }

    @BeforeEach
    void reset() {
        server.resetAll();
        server.stubFor(post("/v1/chat/completions").willReturn(okJson(ANSWER)));
    }

    private static ChatCompletionsClient clientFor(String name, AiProperties.Provider provider) {
        return new ChatCompletionsClient(new AiProperties(name, Map.of(name, provider)));
    }

    private static String url() {
        return server.baseUrl() + "/v1/chat/completions";
    }

    @Test
    void huggingFaceSendsKeyAndModel() {
        var client = clientFor("huggingface", new AiProperties.Provider(url(), "hf_test", true, "meta-llama/Llama-3.1-8B-Instruct", false));

        assertThat(client.complete("prompt")).contains("TICKET");
        server.verify(postRequestedFor(urlEqualTo("/v1/chat/completions"))
                .withHeader("Authorization", equalTo("Bearer hf_test"))
                .withRequestBody(matchingJsonPath("$.model", equalTo("meta-llama/Llama-3.1-8B-Instruct")))
                .withRequestBody(notContaining("reasoning_effort")));
    }

    @Test
    void lmStudioNeedsNoKeyAndTurnsOffReasoning() {
        var client = clientFor("lmstudio", new AiProperties.Provider(url(), "", false, "prism-ml/bonsai-27b", true));

        assertThat(client.complete("prompt")).contains("TICKET");
        server.verify(postRequestedFor(urlEqualTo("/v1/chat/completions"))
                .withoutHeader("Authorization")
                .withRequestBody(matchingJsonPath("$.model", equalTo("prism-ml/bonsai-27b")))
                .withRequestBody(matchingJsonPath("$.reasoning_effort", equalTo("none"))));
    }

    @Test
    void missingRequiredKeyMeansNoCallAndNoResult() {
        var client = clientFor("huggingface", new AiProperties.Provider(url(), "", true, "model", false));

        assertThat(client.complete("prompt")).isEmpty();
        server.verify(0, postRequestedFor(anyUrl()));
    }

    @Test
    void serviceErrorMeansNoResult() {
        server.stubFor(post("/v1/chat/completions").willReturn(serviceUnavailable()));
        var client = clientFor("lmstudio", new AiProperties.Provider(url(), "", false, "model", true));

        assertThat(client.complete("prompt")).isEmpty();
    }

    @Test
    void unknownProviderStopsStartup() {
        var properties = new AiProperties("openai", Map.of("lmstudio", new AiProperties.Provider(url(), "", false, "m", true)));

        assertThatThrownBy(() -> new ChatCompletionsClient(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("openai");
    }
}
