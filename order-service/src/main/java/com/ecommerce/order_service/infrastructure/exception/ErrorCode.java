package com.ecommerce.order_service.infrastructure.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
  UNCATEGORIZED_EXCEPTION(500, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
  ORDER_NOT_FOUND(404, "Order not found", HttpStatus.NOT_FOUND),
  PRODUCT_NOT_FOUND(404, "Product not found in product-service", HttpStatus.NOT_FOUND),
  INSUFFICIENT_STOCK(400, "Product stock is insufficient", HttpStatus.BAD_REQUEST),
  PRODUCT_SERVICE_ERROR(
      503, "Error communicating with product-service", HttpStatus.SERVICE_UNAVAILABLE),
  INVENTORY_SERVICE_ERROR(
      503, "Error communicating with inventory-service", HttpStatus.SERVICE_UNAVAILABLE),
  PAYMENT_FAILED(400, "Payment processing failed", HttpStatus.BAD_REQUEST),
  PAYMENT_SERVICE_ERROR(
      503, "Error communicating with payment-service", HttpStatus.SERVICE_UNAVAILABLE),
  ORDER_CREATION_FAILED(500, "Failed to create order", HttpStatus.INTERNAL_SERVER_ERROR),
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
