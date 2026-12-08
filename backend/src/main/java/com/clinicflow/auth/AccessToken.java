package com.clinicflow.auth;

/**
 * Body of a successful login, and part of the register response.
 *
 * @param expiresIn lifetime in seconds
 */
public record AccessToken(String accessToken, long expiresIn) {

    /** Keeps the token out of logs. */
    @Override
    public String toString() {
        return "AccessToken[accessToken=***, expiresIn=%d]".formatted(expiresIn);
    }
}
