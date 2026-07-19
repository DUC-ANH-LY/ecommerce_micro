package com.ecommerce.payment_service.application.command.interfaces;

public interface CommandHandler<C, R> {
  R handle(C command);
}
