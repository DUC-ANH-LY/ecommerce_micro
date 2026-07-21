package com.ecommerce.product_service.domain.model;

import java.io.Serializable;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Category implements Serializable {
  private String id;
  private String name;
  private String description;
}
