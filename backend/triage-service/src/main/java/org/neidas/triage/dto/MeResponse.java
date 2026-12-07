package org.neidas.triage.dto;

import org.neidas.triage.model.Role;

/** The logged-in user's account and organisation. */
public record MeResponse(Long userId, String email, Long tenantId, String tenantName, Role role) {
}
