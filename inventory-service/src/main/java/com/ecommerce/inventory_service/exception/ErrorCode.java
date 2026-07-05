package com.ecommerce.inventory_service.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
  UNCATEGORIZED_EXCEPTION(500, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
  INVENTORY_NOT_FOUND(404, "Inventory not found for product", HttpStatus.NOT_FOUND),
  INSUFFICIENT_STOCK(400, "Product stock is insufficient", HttpStatus.BAD_REQUEST),
  VALIDATION_ERROR(400, "Validation error", HttpStatus.BAD_REQUEST);

  private final int code;
  private final String message;
  private final HttpStatus statusCode;

  ErrorCode(int code, String message, HttpStatus statusCode) {
    this.code = code;
    this.message = message;
    this.statusCode = statusCode;
  }
}
