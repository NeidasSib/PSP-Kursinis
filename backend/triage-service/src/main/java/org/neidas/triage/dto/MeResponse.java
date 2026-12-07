package org.neidas.triage.dto;

import org.neidas.triage.model.Role;

public record MeResponse(Long userId, String email, Long tenantId, String tenantName, Role role) {
}
