package com.clinicflow.auth;

import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** Requires a valid access token (see {@code SecurityConfig}). */
@RestController
@RequiredArgsConstructor
public class MeController {

    private final MeService meService;

    @GetMapping("/api/me")
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        // sub is always a user UUID: we sign every token ourselves (SessionIssuer).
        return meService.me(UUID.fromString(jwt.getSubject()));
    }
}
