package org.neidas.triage.security;

import org.neidas.triage.model.Role;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Who is making the request, taken from the verified JWT. Controllers receive it as a method parameter.
 *
 * @param userId   the user's ID (token subject)
 * @param tenantId the user's organisation
 * @param role     the user's role in that organisation
 */
public record CurrentUser(Long userId, Long tenantId, Role role) {

    static final String TENANT_CLAIM = "tenant_id";
    static final String ROLE_CLAIM = "role";

    static CurrentUser from(Jwt jwt) {
        Number tenantId = jwt.getClaim(TENANT_CLAIM);
        return new CurrentUser(
                Long.valueOf(jwt.getSubject()),
                tenantId.longValue(),
                Role.valueOf(jwt.getClaimAsString(ROLE_CLAIM)));
    }
}
