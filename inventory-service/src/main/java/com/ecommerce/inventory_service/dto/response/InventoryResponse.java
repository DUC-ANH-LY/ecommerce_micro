package com.ecommerce.inventory_service.dto.response;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryResponse {
  private String productId;
  private Integer quantity;
}
