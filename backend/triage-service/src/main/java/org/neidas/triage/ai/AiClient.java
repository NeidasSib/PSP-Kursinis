package org.neidas.triage.ai;

import java.util.Optional;

/**
 * The only place the rest of the system talks to the language model through.
 * An empty result means "no result": the service failed, timed out or returned nothing usable.
 */
public interface AiClient {

    Optional<String> complete(String prompt);
}
