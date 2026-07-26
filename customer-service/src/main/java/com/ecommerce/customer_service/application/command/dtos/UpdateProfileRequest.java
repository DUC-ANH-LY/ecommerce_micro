package com.ecommerce.customer_service.application.command.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequest {
  private String firstName;
  private String lastName;
  private String phoneNumber;
  private String address;
}
