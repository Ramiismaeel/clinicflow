package com.clinicflow.common.error;

import org.springframework.http.HttpStatus;

/**
 * 400 for request parameters that are well-typed but invalid, e.g. a date range that ends before it
 * starts. Request bodies use {@code @Valid} instead, which also names the fields.
 */
public final class InvalidRequestException extends ApiException {
    public InvalidRequestException(String message) {
        super(message);
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.BAD_REQUEST;
    }
}
