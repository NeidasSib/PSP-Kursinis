package org.neidas.triage.dto;

import org.neidas.triage.model.Tenant;

public record TenantResponse(Long id, String name) {

    public static TenantResponse from(Tenant tenant) {
        return new TenantResponse(tenant.getId(), tenant.getName());
    }
}
