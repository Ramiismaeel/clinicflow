package com.clinicflow.auth;

import jakarta.validation.constraints.NotBlank;

/**
 * Body of {@code POST /api/auth/login}. Only presence is validated: format or length errors
 * would hint at the password rules, so anything else is simply a failed login (401).
 */
public record LoginRequest(@NotBlank String email, @NotBlank String password) {

    /** Keeps the password out of logs and error messages. */
    @Override
    public String toString() {
        return "LoginRequest[email=%s]".formatted(email);
    }
}
