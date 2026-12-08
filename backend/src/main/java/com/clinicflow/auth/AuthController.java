package com.clinicflow.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Public endpoints: everything under {@code /api/auth} is reachable without a token. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final RegistrationService registrationService;
    private final LoginService loginService;
    private final SessionIssuer sessionIssuer;

    /** Creates the business and its owner, then logs the owner in. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        // Issued after register() has committed, so a token never points to rolled-back rows.
        RegistrationService.Registration registration = registrationService.register(request);
        return RegisterResponse.of(registration, sessionIssuer.issue(registration.owner()));
    }

    @PostMapping("/login")
    public AccessToken login(@Valid @RequestBody LoginRequest request) {
        AppUser user = loginService.authenticate(request.email(), request.password());
        return sessionIssuer.issue(user);
    }
}
