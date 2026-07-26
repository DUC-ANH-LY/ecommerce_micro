package com.ecommerce.customer_service.infrastructure.web;

import com.ecommerce.customer_service.application.command.dtos.LoginRequest;
import com.ecommerce.customer_service.application.command.dtos.RegisterCustomerRequest;
import com.ecommerce.customer_service.application.command.dtos.TokenResponse;
import com.ecommerce.customer_service.application.command.dtos.UpdateCustomerProfileCommand;
import com.ecommerce.customer_service.application.command.dtos.UpdateProfileRequest;
import com.ecommerce.customer_service.application.command.imp.LoginCustomerCommandHandler;
import com.ecommerce.customer_service.application.command.imp.RegisterCustomerCommandHandler;
import com.ecommerce.customer_service.application.command.imp.UpdateCustomerProfileCommandHandler;
import com.ecommerce.customer_service.application.query.dtos.CustomerProfileResponse;
import com.ecommerce.customer_service.application.query.dtos.GetCustomerProfileQuery;
import com.ecommerce.customer_service.application.query.imp.GetCustomerProfileQueryHandler;
import com.ecommerce.customer_service.domain.model.Customer;
import jakarta.validation.Valid;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

  private final RegisterCustomerCommandHandler registerCustomerCommandHandler;
  private final LoginCustomerCommandHandler loginCustomerCommandHandler;
  private final GetCustomerProfileQueryHandler getCustomerProfileQueryHandler;
  private final UpdateCustomerProfileCommandHandler updateCustomerProfileCommandHandler;

  @PostMapping("/register")
  public ResponseEntity<CustomerProfileResponse> registerCustomer(
      @Valid @RequestBody RegisterCustomerRequest request) {
    Customer customer = registerCustomerCommandHandler.handle(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(CustomerProfileResponse.fromDomain(customer));
  }

  @PostMapping("/login")
  public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
    TokenResponse tokenResponse = loginCustomerCommandHandler.handle(request);
    return ResponseEntity.ok(tokenResponse);
  }

  @GetMapping("/me")
  public ResponseEntity<CustomerProfileResponse> getCurrentUserProfile(
      @RequestHeader(value = "X-User-Username", required = false) String username,
      @RequestHeader(value = "X-User-Id", required = false) String userId) {
    String identifier = (username != null && !username.isBlank()) ? username : userId;
    if (identifier == null || identifier.isBlank()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    Optional<CustomerProfileResponse> profile =
        getCustomerProfileQueryHandler.handle(new GetCustomerProfileQuery(identifier));
    return profile.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @PutMapping("/me")
  public ResponseEntity<CustomerProfileResponse> updateCurrentUserProfile(
      @RequestHeader(value = "X-User-Username", required = false) String username,
      @RequestHeader(value = "X-User-Id", required = false) String userId,
      @RequestBody UpdateProfileRequest request) {
    String identifier = (username != null && !username.isBlank()) ? username : userId;
    if (identifier == null || identifier.isBlank()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    UpdateCustomerProfileCommand command =
        new UpdateCustomerProfileCommand(
            identifier,
            request.getFirstName(),
            request.getLastName(),
            request.getPhoneNumber(),
            request.getAddress());

    Customer updated = updateCustomerProfileCommandHandler.handle(command);
    return ResponseEntity.ok(CustomerProfileResponse.fromDomain(updated));
  }

  @GetMapping("/{id}")
  public ResponseEntity<CustomerProfileResponse> getCustomerById(@PathVariable String id) {
    Optional<CustomerProfileResponse> profile =
        getCustomerProfileQueryHandler.handle(new GetCustomerProfileQuery(id));
    return profile.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }
}
