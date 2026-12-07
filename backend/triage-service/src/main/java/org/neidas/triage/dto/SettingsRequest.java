package org.neidas.triage.dto;

import jakarta.validation.constraints.NotNull;
import org.neidas.triage.model.Priority;

/** New organisation settings. Only an ADMIN may send them. */
public record SettingsRequest(@NotNull Priority featurePriority) {
}
