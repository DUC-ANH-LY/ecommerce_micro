package com.ecommerce.customer_service.application.port.interfaces;

import com.ecommerce.customer_service.domain.model.Customer;
import java.util.Optional;

public interface CustomerRepository {
  Customer save(Customer customer);

  Optional<Customer> findById(String id);

  Optional<Customer> findByUsername(String username);

  Optional<Customer> findByEmail(String email);
}
