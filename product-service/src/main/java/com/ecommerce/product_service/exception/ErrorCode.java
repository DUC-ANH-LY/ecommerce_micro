package com.ecommerce.product_service.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
  UNCATEGORIZED_EXCEPTION(500, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
  PRODUCT_NOT_FOUND(404, "Product not found", HttpStatus.NOT_FOUND),
  CATEGORY_NOT_FOUND(404, "Category not found", HttpStatus.NOT_FOUND),
  INVALID_KEY(400, "Invalid message key", HttpStatus.BAD_REQUEST),
  VALIDATION_ERROR(400, "Validation error", HttpStatus.BAD_REQUEST),
  INVENTORY_SERVICE_ERROR(
      503, "Error communicating with inventory-service", HttpStatus.SERVICE_UNAVAILABLE);

  private final int code;
  private final String message;
  private final HttpStatus statusCode;

  ErrorCode(int code, String message, HttpStatus statusCode) {
    this.code = code;
    this.message = message;
    this.statusCode = statusCode;
  }
}
