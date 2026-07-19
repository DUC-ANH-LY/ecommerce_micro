package com.ecommerce.inventory_service.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Inventory {
  private Long id;
  private String productId;
  private Integer quantity;
}
