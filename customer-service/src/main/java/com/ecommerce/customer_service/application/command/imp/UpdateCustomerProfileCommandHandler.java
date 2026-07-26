package com.ecommerce.customer_service.application.command.imp;

import com.ecommerce.customer_service.application.command.dtos.UpdateCustomerProfileCommand;
import com.ecommerce.customer_service.application.command.interfaces.CommandHandler;
import com.ecommerce.customer_service.application.port.interfaces.CustomerRepository;
import com.ecommerce.customer_service.domain.model.Customer;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UpdateCustomerProfileCommandHandler
    implements CommandHandler<UpdateCustomerProfileCommand, Customer> {

  private final CustomerRepository customerRepository;

  @Override
  public Customer handle(UpdateCustomerProfileCommand command) {
    Optional<Customer> existingOpt = customerRepository.findByUsername(command.usernameOrId());
    if (existingOpt.isEmpty()) {
      existingOpt = customerRepository.findById(command.usernameOrId());
    }

    if (existingOpt.isEmpty()) {
      throw new IllegalArgumentException(
          "Customer profile not found for identifier: " + command.usernameOrId());
    }

    Customer existing = existingOpt.get();
    if (command.firstName() != null) {
      existing.setFirstName(command.firstName());
    }
    if (command.lastName() != null) {
      existing.setLastName(command.lastName());
    }
    if (command.phoneNumber() != null) {
      existing.setPhoneNumber(command.phoneNumber());
    }
    if (command.address() != null) {
      existing.setAddress(command.address());
    }

    Customer updated = customerRepository.save(existing);
    log.info("Updated customer profile for '{}'", command.usernameOrId());
    return updated;
  }
}
