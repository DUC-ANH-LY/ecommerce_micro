package com.ecommerce.payment_service.infrastructure.config;

import com.ecommerce.payment_service.application.command.dtos.ProcessPaymentCommand;
import com.ecommerce.payment_service.application.command.imp.ProcessPaymentCommandHandler;
import com.ecommerce.payment_service.application.command.interfaces.CommandHandler;
import com.ecommerce.payment_service.application.port.interfaces.PaymentRepository;
import com.ecommerce.payment_service.infrastructure.persistence.TransactionalCommandHandlerDecorator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class ApplicationConfig {

  @Bean
  public CommandHandler<ProcessPaymentCommand, Void> processPaymentCommandHandler(
      PaymentRepository paymentRepository, TransactionTemplate transactionTemplate) {
    ProcessPaymentCommandHandler rawHandler = new ProcessPaymentCommandHandler(paymentRepository);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }
}
