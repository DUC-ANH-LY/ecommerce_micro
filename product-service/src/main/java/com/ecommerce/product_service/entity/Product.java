package com.ecommerce.product_service.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Set;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Document(collection = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product implements Serializable {
  @Id private String id;

  private String name;
  private String description;
  private BigDecimal price;

  @Transient private Integer stock;

  @DocumentReference(lazy = true)
  private Set<Category> categories;
}
