package com.ecommerce.customer_service.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer {
  private String id;
  private String name;
  private String email;
}
