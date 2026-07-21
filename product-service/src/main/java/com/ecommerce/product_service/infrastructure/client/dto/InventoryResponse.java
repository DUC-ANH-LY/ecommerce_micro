package com.ecommerce.product_service.infrastructure.client.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryResponse {
  private String productId;
  private Integer quantity;
}
