package com.ecommerce.product_service.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(5000, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
    PRODUCT_NOT_FOUND(4041, "Product not found", HttpStatus.NOT_FOUND),
    CATEGORY_NOT_FOUND(4042, "Category not found", HttpStatus.NOT_FOUND),
    INVALID_KEY(4001, "Invalid message key", HttpStatus.BAD_REQUEST),
    VALIDATION_ERROR(4002, "Validation error", HttpStatus.BAD_REQUEST);

    private final int code;
    private final String message;
    private final HttpStatus statusCode;

    ErrorCode(int code, String message, HttpStatus statusCode) {
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }
}
