package com.ecommerce.customer_service.application.command.imp;

import com.ecommerce.customer_service.application.command.dtos.RegisterCustomerRequest;
import com.ecommerce.customer_service.application.command.interfaces.CommandHandler;
import com.ecommerce.customer_service.application.port.interfaces.CustomerRepository;
import com.ecommerce.customer_service.application.port.interfaces.IdentityProviderPort;
import com.ecommerce.customer_service.domain.model.Customer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterCustomerCommandHandler
    implements CommandHandler<RegisterCustomerRequest, Customer> {

  private final IdentityProviderPort identityProviderPort;
  private final CustomerRepository customerRepository;

  @Override
  public Customer handle(RegisterCustomerRequest request) {
    // Check if email or username already exists locally
    if (customerRepository.findByUsername(request.getUsername()).isPresent()) {
      throw new IllegalArgumentException(
          "Username '" + request.getUsername() + "' is already taken.");
    }
    if (customerRepository.findByEmail(request.getEmail()).isPresent()) {
      throw new IllegalArgumentException(
          "Email '" + request.getEmail() + "' is already registered.");
    }

    // 1. Register user in Keycloak and obtain Keycloak User ID
    String keycloakId =
        identityProviderPort.registerUser(
            request.getUsername(),
            request.getEmail(),
            request.getPassword(),
            request.getFirstName(),
            request.getLastName());

    // 2. Persist Customer Profile in customer_db
    Customer customer =
        Customer.builder()
            .id(keycloakId)
            .username(request.getUsername())
            .email(request.getEmail())
            .firstName(request.getFirstName())
            .lastName(request.getLastName())
            .phoneNumber(request.getPhoneNumber())
            .address(request.getAddress())
            .build();

    Customer savedCustomer = customerRepository.save(customer);
    log.info(
        "Saved customer profile locally for username '{}' with ID '{}'",
        request.getUsername(),
        keycloakId);
    return savedCustomer;
  }
}
