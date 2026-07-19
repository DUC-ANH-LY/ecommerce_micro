package com.ecommerce.customer_service.application.query.imp;

import com.ecommerce.customer_service.application.query.dtos.GetCustomerQuery;
import com.ecommerce.customer_service.application.query.interfaces.CustomerQueryPort;
import com.ecommerce.customer_service.application.query.interfaces.QueryHandler;
import com.ecommerce.customer_service.domain.model.Customer;
import java.util.Optional;

public class GetCustomerQueryHandler implements QueryHandler<GetCustomerQuery, Optional<Customer>> {

  private final CustomerQueryPort customerQueryPort;

  public GetCustomerQueryHandler(CustomerQueryPort customerQueryPort) {
    this.customerQueryPort = customerQueryPort;
  }

  @Override
  public Optional<Customer> handle(GetCustomerQuery query) {
    return customerQueryPort.getCustomer(query.id());
  }
}
