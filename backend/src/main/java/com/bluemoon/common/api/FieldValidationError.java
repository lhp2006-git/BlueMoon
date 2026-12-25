package com.bluemoon.common.api;

public record FieldValidationError(
        String field,
        String message
) {
}
