package com.ecommerce.customer_service.infrastructure.config;

import com.ecommerce.customer_service.application.command.dtos.CreateCustomerCommand;
import com.ecommerce.customer_service.application.command.imp.CreateCustomerCommandHandler;
import com.ecommerce.customer_service.application.command.interfaces.CommandHandler;
import com.ecommerce.customer_service.application.port.interfaces.CustomerRepository;
import com.ecommerce.customer_service.application.query.dtos.GetCustomerQuery;
import com.ecommerce.customer_service.application.query.imp.GetCustomerQueryHandler;
import com.ecommerce.customer_service.application.query.interfaces.CustomerQueryPort;
import com.ecommerce.customer_service.application.query.interfaces.QueryHandler;
import com.ecommerce.customer_service.domain.model.Customer;
import com.ecommerce.customer_service.infrastructure.persistence.TransactionalCommandHandlerDecorator;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class ApplicationConfig {

  @Bean
  public CommandHandler<CreateCustomerCommand, Customer> createCustomerCommandHandler(
      CustomerRepository customerRepository, TransactionTemplate transactionTemplate) {
    CreateCustomerCommandHandler rawHandler = new CreateCustomerCommandHandler(customerRepository);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }

  @Bean
  public QueryHandler<GetCustomerQuery, Optional<Customer>> getCustomerQueryHandler(
      CustomerQueryPort customerQueryPort) {
    return new GetCustomerQueryHandler(customerQueryPort);
  }

  @Bean
  public org.springframework.web.client.RestTemplate restTemplate() {
    return new org.springframework.web.client.RestTemplate();
  }
}
