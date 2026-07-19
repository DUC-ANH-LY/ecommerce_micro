package com.ecommerce.product_service.infrastructure.persistence;

import java.io.Serializable;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "categories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryMongoEntity implements Serializable {
  @Id private String id;
  private String name;
  private String description;
}
