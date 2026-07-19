package com.ecommerce.customer_service.application.command.imp;

import com.ecommerce.customer_service.application.command.dtos.CreateCustomerCommand;
import com.ecommerce.customer_service.application.command.interfaces.CommandHandler;
import com.ecommerce.customer_service.application.port.interfaces.CustomerRepository;
import com.ecommerce.customer_service.domain.model.Customer;

public class CreateCustomerCommandHandler implements CommandHandler<CreateCustomerCommand, Customer> {

  private final CustomerRepository customerRepository;

  public CreateCustomerCommandHandler(CustomerRepository customerRepository) {
    this.customerRepository = customerRepository;
  }

  @Override
  public Customer handle(CreateCustomerCommand command) {
    Customer customer =
        Customer.builder()
            .id(command.id())
            .name(command.name())
            .email(command.email())
            .build();
    return customerRepository.save(customer);
  }
}
