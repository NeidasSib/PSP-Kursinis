package org.neidas.triage.ai;

import java.util.Optional;

/** Gateway to the language model. The rest of the system does not know which AI service is behind it. */
public interface AiClient {

    /**
     * Sends one prompt and returns the model's text answer.
     *
     * @param prompt the full prompt
     * @return the answer, or empty if the service failed, timed out or returned no usable text
     */
    Optional<String> complete(String prompt);
}
