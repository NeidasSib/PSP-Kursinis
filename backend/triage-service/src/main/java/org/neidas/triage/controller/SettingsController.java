package org.neidas.triage.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.SettingsRequest;
import org.neidas.triage.dto.SettingsResponse;
import org.neidas.triage.security.CurrentUser;
import org.neidas.triage.service.TenantSettingsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Settings of the caller's own organisation. There is no way to name another organisation here. */
@RestController
@RequestMapping("/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final TenantSettingsService settingsService;

    /** {@code GET /settings}: the organisation's settings; any role may read them. */
    @GetMapping
    public SettingsResponse getSettings(CurrentUser user) {
        return SettingsResponse.of(user.tenantId(), settingsService.settingsFor(user.tenantId()));
    }

    /** {@code PUT /settings}: only an ADMIN may change settings; an AGENT gets 403 Forbidden. */
    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public SettingsResponse updateSettings(CurrentUser user, @RequestBody @Valid SettingsRequest request) {
        return SettingsResponse.of(user.tenantId(), settingsService.update(user.tenantId(), request));
    }
}
