package org.neidas.triage.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.LoginRequest;
import org.neidas.triage.dto.LoginResponse;
import org.neidas.triage.dto.MeResponse;
import org.neidas.triage.security.CurrentUser;
import org.neidas.triage.service.AuthService;
import org.springframework.web.bind.annotation.*;

/** Login and the logged-in user's own details. Login is the only endpoint that needs no token. */
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** {@code POST /auth/login}: 200 with an access token, or 401 for a wrong email or password. */
    @PostMapping("/auth/login")
    public LoginResponse login(@RequestBody @Valid LoginRequest request) {
        return authService.login(request);
    }

    /** {@code GET /me}: the caller's account, organisation and role. */
    @GetMapping("/me")
    public MeResponse me(CurrentUser currentUser) {
        return authService.me(currentUser);
    }
}
