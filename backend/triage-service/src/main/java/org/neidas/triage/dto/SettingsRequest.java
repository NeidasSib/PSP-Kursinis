package org.neidas.triage.dto;

import jakarta.validation.constraints.NotNull;
import org.neidas.triage.model.Priority;

public record SettingsRequest(@NotNull Priority featurePriority) {
}
