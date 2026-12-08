package com.clinicflow.auth;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.common.error.UnauthorizedException;

/**
 * Checks email + password credentials only. Issuing the session is {@link SessionIssuer}'s job,
 * so a future Google sign-in can skip this class and reuse the issuer.
 */
@Service
public class LoginService {

    /** Same message for an unknown email and a wrong password: no user enumeration. */
    static final String INVALID_CREDENTIALS = "Email or password is incorrect.";

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Compared against when the email is unknown, so that case takes as long as a wrong
     * password. Otherwise the response time would reveal which emails have an account.
     */
    private final String dummyHash;

    public LoginService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    /** @throws UnauthorizedException if the email is unknown or the password is wrong */
    @Transactional(readOnly = true)
    public AppUser authenticate(String email, String rawPassword) {
        // BCrypt throws for input over 72 bytes (a 500). No stored password can be that long
        // (ValidPassword), so such a login can only fail.
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > ValidPassword.MAX_BYTES) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        Optional<AppUser> user = appUserRepository.findByEmail(EmailNormalizer.normalize(email));
        String hash = user.map(AppUser::getPasswordHash).orElse(dummyHash);
        boolean matches = passwordEncoder.matches(rawPassword, hash);
        if (user.isEmpty() || !matches) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        return user.get();
    }
}
