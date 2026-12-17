package com.clinicflow.common.error;

import org.springframework.http.HttpStatus;

public abstract sealed class ApiException extends RuntimeException
        permits InvalidRequestException, NotFoundException, ConflictException, BusinessRuleException,
                UnauthorizedException {

    protected ApiException(String message) {
        super(message);
    }

    public abstract HttpStatus status();
}
