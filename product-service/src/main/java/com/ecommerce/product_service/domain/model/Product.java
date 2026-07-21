package com.ecommerce.product_service.domain.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Set;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product implements Serializable {
  private String id;
  private String name;
  private String description;
  private BigDecimal price;
  private Integer stock;
  private Set<Category> categories;
}
