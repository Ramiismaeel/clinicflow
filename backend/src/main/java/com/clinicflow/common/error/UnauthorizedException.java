package com.clinicflow.common.error;

import org.springframework.http.HttpStatus;

/** 401 raised by our own code, e.g. a failed login. Missing or invalid tokens are handled by Spring Security. */
public final class UnauthorizedException extends ApiException {
    public UnauthorizedException(String message) {
        super(message);
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.UNAUTHORIZED;
    }
}
