package org.neidas.triage.dto;

import jakarta.validation.constraints.NotNull;
import org.neidas.triage.model.Priority;

/** A support agent changes the priority of a ticket by hand. */
public record TicketUpdateRequest(@NotNull Priority priority) {
}
