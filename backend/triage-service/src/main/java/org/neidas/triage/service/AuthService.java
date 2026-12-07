package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.LoginRequest;
import org.neidas.triage.dto.LoginResponse;
import org.neidas.triage.dto.MeResponse;
import org.neidas.triage.model.AppUser;
import org.neidas.triage.model.Tenant;
import org.neidas.triage.repository.AppUserRepository;
import org.neidas.triage.repository.TenantRepository;
import org.neidas.triage.security.CurrentUser;
import org.neidas.triage.security.TokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Logs users in and describes the logged-in user. */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final AppUserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    /**
     * Checks the email and password and issues an access token with the user's tenant and role.
     *
     * @param request email and password
     * @return the signed token and who it belongs to
     * @throws AuthenticationFailedException if the user is unknown or the password is wrong (same answer for both)
     */
    public LoginResponse login(LoginRequest request) {
        AppUser user = userRepository.findByEmailIgnoreCase(request.email())
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new AuthenticationFailedException("Invalid email or password"));
        return new LoginResponse(tokenService.issue(user), TOKEN_TYPE, tokenService.tokenLifetime().toSeconds(),
                user.getTenantId(), user.getRole());
    }

    /**
     * @param currentUser the caller, from the verified token
     * @return the caller's account and organisation name
     * @throws AuthenticationFailedException if the user was deleted after the token was issued
     */
    public MeResponse me(CurrentUser currentUser) {
        AppUser user = userRepository.findById(currentUser.userId())
                .orElseThrow(() -> new AuthenticationFailedException("User no longer exists"));
        String tenantName = tenantRepository.findById(user.getTenantId()).map(Tenant::getName).orElse(null);
        return new MeResponse(user.getId(), user.getEmail(), user.getTenantId(), tenantName, user.getRole());
    }
}
