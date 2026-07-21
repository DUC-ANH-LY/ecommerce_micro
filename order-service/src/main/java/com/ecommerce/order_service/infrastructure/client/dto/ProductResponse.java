package com.ecommerce.order_service.infrastructure.client.dto;

import java.math.BigDecimal;
import java.util.Set;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductResponse {
  private String id;
  private String name;
  private String description;
  private BigDecimal price;
  private Integer stock;
  private Set<CategoryResponse> categories;

  @Getter
  @Setter
  @NoArgsConstructor
  @AllArgsConstructor
  @Builder
  public static class CategoryResponse {
    private String id;
    private String name;
    private String description;
  }
}
