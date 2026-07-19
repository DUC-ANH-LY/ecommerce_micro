package com.ecommerce.inventory_service.application.query.dtos;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryResponse {
  private String productId;
  private Integer quantity;
}
