package org.neidas.triage.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.LoginRequest;
import org.neidas.triage.dto.LoginResponse;
import org.neidas.triage.dto.MeResponse;
import org.neidas.triage.security.CurrentUser;
import org.neidas.triage.service.AuthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/auth/login")
    public LoginResponse login(@RequestBody @Valid LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public MeResponse me(CurrentUser currentUser) {
        return authService.me(currentUser);
    }
}
