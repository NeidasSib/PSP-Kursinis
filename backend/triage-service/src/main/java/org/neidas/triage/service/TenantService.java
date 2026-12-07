package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.TenantResponse;
import org.neidas.triage.repository.TenantRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;

    public List<TenantResponse> getTenants() {
        return tenantRepository.findAll().stream().map(TenantResponse::from).toList();
    }

    public void requireExisting(Long tenantId) {
        if (!tenantRepository.existsById(tenantId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown tenant: " + tenantId);
        }
    }
}
