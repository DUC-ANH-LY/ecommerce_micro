package com.ecommerce.inventory_service.application.command.interfaces;

public interface CommandHandler<C, R> {
  R handle(C command);
}
