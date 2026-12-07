package org.neidas.triage.dto;

import org.neidas.triage.model.Role;

/**
 * Result of a successful login.
 *
 * @param accessToken      signed JWT to send as {@code Authorization: Bearer <token>}
 * @param tokenType        always {@code Bearer}
 * @param expiresInSeconds how long the token stays valid
 * @param tenantId         the user's organisation
 * @param role             the user's role
 */
public record LoginResponse(String accessToken, String tokenType, long expiresInSeconds, Long tenantId, Role role) {
}
