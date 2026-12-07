package org.neidas.triage.dto;

import org.neidas.triage.model.Role;

public record LoginResponse(String accessToken, String tokenType, long expiresInSeconds, Long tenantId, Role role) {
}
