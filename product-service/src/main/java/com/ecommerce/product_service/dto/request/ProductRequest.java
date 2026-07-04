package com.ecommerce.product_service.dto.request;

import java.math.BigDecimal;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductRequest {
  private String name;
  private String description;
  private BigDecimal price;
  private Integer stock;
  private Set<String> categoryIds;
}
