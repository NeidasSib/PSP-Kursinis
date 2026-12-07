package org.neidas.triage.dto;

import jakarta.validation.constraints.NotBlank;

/** Login form: email and password. */
public record LoginRequest(@NotBlank String email, @NotBlank String password) {
}
