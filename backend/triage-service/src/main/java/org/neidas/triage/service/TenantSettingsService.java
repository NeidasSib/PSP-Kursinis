package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.SettingsRequest;
import org.neidas.triage.model.Tenant;
import org.neidas.triage.model.TenantSettings;
import org.neidas.triage.repository.TenantRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Reads and changes the settings of a tenant. Settings live in the database, so every API process sees the same values. */
@Service
@RequiredArgsConstructor
public class TenantSettingsService {

    private final TenantRepository tenantRepository;

    public TenantSettings settingsFor(Long tenantId) {
        return TenantSettings.of(findTenant(tenantId));
    }

    @Transactional
    public TenantSettings update(Long tenantId, SettingsRequest request) {
        Tenant tenant = findTenant(tenantId);
        tenant.setFeaturePriority(request.featurePriority());
        return TenantSettings.of(tenantRepository.save(tenant));
    }

    private Tenant findTenant(Long tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown tenant: " + tenantId));
    }
}
