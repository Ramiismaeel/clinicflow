package com.clinicflow.common.error;

public record ValidationError(String field, String message) {
}
