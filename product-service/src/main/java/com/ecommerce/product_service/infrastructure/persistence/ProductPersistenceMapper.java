package com.ecommerce.product_service.infrastructure.persistence;

import com.ecommerce.product_service.domain.model.Product;
import java.util.Collections;
import java.util.stream.Collectors;

public class ProductPersistenceMapper {

  public static Product toDomain(ProductMongoEntity entity) {
    if (entity == null) {
      return null;
    }
    return Product.builder()
        .id(entity.getId())
        .name(entity.getName())
        .description(entity.getDescription())
        .price(entity.getPrice())
        .categories(
            entity.getCategories() == null
                ? Collections.emptySet()
                : entity.getCategories().stream()
                    .map(CategoryPersistenceMapper::toDomain)
                    .collect(Collectors.toSet()))
        .build();
  }

  public static ProductMongoEntity toMongoEntity(Product domain) {
    if (domain == null) {
      return null;
    }
    return ProductMongoEntity.builder()
        .id(domain.getId())
        .name(domain.getName())
        .description(domain.getDescription())
        .price(domain.getPrice())
        .categories(
            domain.getCategories() == null
                ? Collections.emptySet()
                : domain.getCategories().stream()
                    .map(CategoryPersistenceMapper::toMongoEntity)
                    .collect(Collectors.toSet()))
        .build();
  }
}
