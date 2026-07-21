package com.ecommerce.customer_service.application.query.interfaces;

import com.ecommerce.customer_service.domain.model.Customer;
import java.util.Optional;

public interface CustomerQueryPort {
  Optional<Customer> getCustomer(String id);
}
