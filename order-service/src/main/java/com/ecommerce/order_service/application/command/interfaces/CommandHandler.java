package com.ecommerce.order_service.application.command.interfaces;

public interface CommandHandler<C, R> {
  R handle(C command);
}
