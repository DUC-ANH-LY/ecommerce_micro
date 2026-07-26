package com.ecommerce.customer_service.application.query.dtos;

import com.ecommerce.customer_service.domain.model.Customer;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerProfileResponse {
  private String id;
  private String username;
  private String email;
  private String firstName;
  private String lastName;
  private String phoneNumber;
  private String address;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public static CustomerProfileResponse fromDomain(Customer customer) {
    if (customer == null) {
      return null;
    }
    return CustomerProfileResponse.builder()
        .id(customer.getId())
        .username(customer.getUsername())
        .email(customer.getEmail())
        .firstName(customer.getFirstName())
        .lastName(customer.getLastName())
        .phoneNumber(customer.getPhoneNumber())
        .address(customer.getAddress())
        .createdAt(customer.getCreatedAt())
        .updatedAt(customer.getUpdatedAt())
        .build();
  }
}
