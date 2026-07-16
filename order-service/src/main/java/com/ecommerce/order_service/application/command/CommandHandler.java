package com.ecommerce.order_service.application.command;

public interface CommandHandler<C, R> {
  R handle(C command);
}
