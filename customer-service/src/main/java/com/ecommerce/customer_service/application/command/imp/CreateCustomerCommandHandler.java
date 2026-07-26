package com.ecommerce.customer_service.application.command.imp;

import com.ecommerce.customer_service.application.command.dtos.CreateCustomerCommand;
import com.ecommerce.customer_service.application.command.interfaces.CommandHandler;
import com.ecommerce.customer_service.application.port.interfaces.CustomerRepository;
import com.ecommerce.customer_service.domain.model.Customer;

public class CreateCustomerCommandHandler
    implements CommandHandler<CreateCustomerCommand, Customer> {

  private final CustomerRepository customerRepository;

  public CreateCustomerCommandHandler(CustomerRepository customerRepository) {
    this.customerRepository = customerRepository;
  }

  @Override
  public Customer handle(CreateCustomerCommand command) {
    Customer customer =
        Customer.builder()
            .id(command.id())
            .username(command.username())
            .email(command.email())
            .firstName(command.firstName())
            .lastName(command.lastName())
            .build();
    return customerRepository.save(customer);
  }
}
