package com.ecommerce.customer_service.application.query.imp;

import com.ecommerce.customer_service.application.port.interfaces.CustomerRepository;
import com.ecommerce.customer_service.application.query.dtos.CustomerProfileResponse;
import com.ecommerce.customer_service.application.query.dtos.GetCustomerProfileQuery;
import com.ecommerce.customer_service.application.query.interfaces.QueryHandler;
import com.ecommerce.customer_service.domain.model.Customer;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetCustomerProfileQueryHandler
    implements QueryHandler<GetCustomerProfileQuery, Optional<CustomerProfileResponse>> {

  private final CustomerRepository customerRepository;

  @Override
  public Optional<CustomerProfileResponse> handle(GetCustomerProfileQuery query) {
    String identifier = query.usernameOrId();
    if (identifier == null || identifier.isBlank()) {
      return Optional.empty();
    }

    // Try finding by username first, then by ID
    Optional<Customer> customerOpt = customerRepository.findByUsername(identifier);
    if (customerOpt.isEmpty()) {
      customerOpt = customerRepository.findById(identifier);
    }

    return customerOpt.map(CustomerProfileResponse::fromDomain);
  }
}
