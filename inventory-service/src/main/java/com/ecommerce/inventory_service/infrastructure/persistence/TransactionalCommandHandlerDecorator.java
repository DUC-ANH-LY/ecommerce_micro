package com.ecommerce.inventory_service.infrastructure.persistence;

import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import org.springframework.transaction.support.TransactionTemplate;

public class TransactionalCommandHandlerDecorator<C, R> implements CommandHandler<C, R> {

  private final CommandHandler<C, R> delegate;
  private final TransactionTemplate transactionTemplate;

  public TransactionalCommandHandlerDecorator(
      CommandHandler<C, R> delegate, TransactionTemplate transactionTemplate) {
    this.delegate = delegate;
    this.transactionTemplate = transactionTemplate;
  }

  @Override
  public R handle(C command) {
    return transactionTemplate.execute(status -> delegate.handle(command));
  }
}
