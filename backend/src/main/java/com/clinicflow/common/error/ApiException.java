package com.clinicflow.common.error;

import org.springframework.http.HttpStatus;

public abstract sealed class ApiException extends RuntimeException
        permits NotFoundException, ConflictException, BusinessRuleException {

    protected ApiException(String message) {
        super(message);
    }

    public abstract HttpStatus status();
}
