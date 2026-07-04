package com.ecommerce.order_service.dto.request;

import java.math.BigDecimal;
import java.util.Set;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductRequest {
  private String name;
  private String description;
  private BigDecimal price;
  private Integer stock;
  private Set<String> categoryIds;
}
