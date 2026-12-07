package org.neidas.triage.security;

import org.neidas.triage.model.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/** Issues signed access tokens. Everything the server needs about the caller is inside the token. */
@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final Duration tokenLifetime;

    public TokenService(JwtEncoder jwtEncoder, @Value("${security.jwt.lifetime}") Duration tokenLifetime) {
        this.jwtEncoder = jwtEncoder;
        this.tokenLifetime = tokenLifetime;
    }

    public String issue(AppUser user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("triage-service")
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(tokenLifetime))
                .claim(CurrentUser.TENANT_CLAIM, user.getTenantId())
                .claim(CurrentUser.ROLE_CLAIM, user.getRole().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public Duration tokenLifetime() {
        return tokenLifetime;
    }
}
