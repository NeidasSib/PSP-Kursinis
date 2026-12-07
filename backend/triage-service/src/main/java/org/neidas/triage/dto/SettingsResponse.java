package org.neidas.triage.dto;

import org.neidas.triage.model.Priority;
import org.neidas.triage.model.TenantSettings;

/** An organisation's settings as returned by the API. */
public record SettingsResponse(Long tenantId, Priority featurePriority) {

    public static SettingsResponse of(Long tenantId, TenantSettings settings) {
        return new SettingsResponse(tenantId, settings.featurePriority());
    }
}
