package org.neidas.triage.controller;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.TenantResponse;
import org.neidas.triage.service.TenantService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @GetMapping
    public List<TenantResponse> getTenants() {
        return tenantService.getTenants();
    }
}
