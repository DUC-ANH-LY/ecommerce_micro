package com.ecommerce.product_service.infrastructure.persistence;

import com.ecommerce.product_service.domain.model.Category;

public class CategoryPersistenceMapper {

  public static Category toDomain(CategoryMongoEntity entity) {
    if (entity == null) {
      return null;
    }
    return Category.builder()
        .id(entity.getId())
        .name(entity.getName())
        .description(entity.getDescription())
        .build();
  }

  public static CategoryMongoEntity toMongoEntity(Category domain) {
    if (domain == null) {
      return null;
    }
    return CategoryMongoEntity.builder()
        .id(domain.getId())
        .name(domain.getName())
        .description(domain.getDescription())
        .build();
  }
}
