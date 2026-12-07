package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.SettingsRequest;
import org.neidas.triage.model.Tenant;
import org.neidas.triage.model.TenantSettings;
import org.neidas.triage.repository.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads and changes a tenant's settings. They live in the database, so every API process sees the same values. */
@Service
@RequiredArgsConstructor
public class TenantSettingsService {

    private final TenantRepository tenantRepository;

    /**
     * @param tenantId the tenant
     * @return the tenant's current settings
     * @throws NotFoundException if the tenant does not exist
     */
    public TenantSettings settingsFor(Long tenantId) {
        return TenantSettings.of(findTenant(tenantId));
    }

    /**
     * Changes the settings of the given tenant only.
     *
     * @param tenantId the caller's tenant
     * @param request  the new settings
     * @return the settings after the change
     * @throws NotFoundException if the tenant does not exist
     */
    @Transactional
    public TenantSettings update(Long tenantId, SettingsRequest request) {
        Tenant tenant = findTenant(tenantId);
        tenant.setFeaturePriority(request.featurePriority());
        return TenantSettings.of(tenantRepository.save(tenant));
    }

    private Tenant findTenant(Long tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new NotFoundException("Unknown tenant: " + tenantId));
    }
}
