package com.ecommerce.order_service.application.exception.imp;

public class OrderApplicationException extends RuntimeException {
  public OrderApplicationException(String message) {
    super(message);
  }

  public OrderApplicationException(String message, Throwable cause) {
    super(message, cause);
  }
}
