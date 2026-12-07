package org.neidas.triage.api;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.neidas.triage.api.TestLogin.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ApiTest
class AuthTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AiClient aiClient;

    @Test
    void loginReturnsTokenWithUsersTenantAndRole() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(GLOBEX_ADMIN, SAMPLE_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.tenantId").value(2))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void wrongPasswordOrUnknownUserIsRejected() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(ACME_ADMIN, "wrong")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("nobody@acme.test", SAMPLE_PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meShowsLoggedInUsersOrganisation() throws Exception {
        mockMvc.perform(get("/me").header(HttpHeaders.AUTHORIZATION, bearer(mockMvc, ACME_AGENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(ACME_AGENT))
                .andExpect(jsonPath("$.tenantName").value("Acme Software"))
                .andExpect(jsonPath("$.role").value("AGENT"));
    }

    @Test
    void requestsWithoutValidTokenAreRejected() throws Exception {
        mockMvc.perform(get("/tickets")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/tickets").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void forgedTokenClaimingAnotherTenantIsRejected() throws Exception {
        // Signed with a key the server does not know, claiming to be an Acme admin.
        var otherKey = new SecretKeySpec("attacker-secret-attacker-secret-0123456789".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        String forged = new NimbusJwtEncoder(new ImmutableSecret<>(otherKey)).encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject("1").claim("tenant_id", 1).claim("role", "ADMIN")
                        .expiresAt(Instant.now().plusSeconds(600)).build())).getTokenValue();

        mockMvc.perform(get("/tickets/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    private static String loginJson(String email, String password) {
        return "{\"email\": \"" + email + "\", \"password\": \"" + password + "\"}";
    }
}
