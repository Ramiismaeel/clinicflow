package com.clinicflow.common.error;

import org.springframework.http.HttpStatus;

public final class BusinessRuleException extends ApiException {
    public BusinessRuleException(String message) {
        super(message);
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.UNPROCESSABLE_CONTENT;
    }
}
