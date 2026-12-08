package com.clinicflow.auth;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.clinicflow.tenant.TenantContextFilter;

import lombok.RequiredArgsConstructor;

/**
 * The one place a session is issued for an already authenticated user, kept apart from any
 * credential check: password login and registration use it today, Google sign-in later.
 * CF-31 adds the rotating refresh token cookie here.
 */
@Service
@RequiredArgsConstructor
public class SessionIssuer {

    /**
     * Custom claims. {@code sub} is the user id (never the email). The tenant claim's name is
     * owned by the tenant package, which reads it, so {@code tenant} never depends on {@code auth}.
     */
    public static final String TENANT_ID_CLAIM = TenantContextFilter.TENANT_ID_CLAIM;
    public static final String ROLE_CLAIM = "role";

    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;

    public AccessToken issue(AppUser user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(properties.accessTokenTtl()))
                .claim(TENANT_ID_CLAIM, user.getTenantId().toString())
                .claim(ROLE_CLAIM, user.getRole().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, properties.accessTokenTtl().toSeconds());
    }
}
