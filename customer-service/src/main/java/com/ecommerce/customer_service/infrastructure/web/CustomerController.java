package com.ecommerce.customer_service.infrastructure.web;

import com.ecommerce.customer_service.application.command.dtos.CreateCustomerCommand;
import com.ecommerce.customer_service.application.command.interfaces.CommandHandler;
import com.ecommerce.customer_service.application.query.dtos.GetCustomerQuery;
import com.ecommerce.customer_service.application.query.interfaces.QueryHandler;
import com.ecommerce.customer_service.domain.model.Customer;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

  private final CommandHandler<CreateCustomerCommand, Customer> createCustomerCommandHandler;
  private final QueryHandler<GetCustomerQuery, Optional<Customer>> getCustomerQueryHandler;

  @PostMapping
  public ResponseEntity<Customer> createCustomer(@RequestBody CreateCustomerCommand command) {
    return ResponseEntity.ok(createCustomerCommandHandler.handle(command));
  }

  @GetMapping("/{id}")
  public ResponseEntity<Customer> getCustomer(@PathVariable String id) {
    Optional<Customer> customer = getCustomerQueryHandler.handle(new GetCustomerQuery(id));
    return customer
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.notFound().build());
  }
}
