package com.ecommerce.inventory_service.infrastructure.persistence;

import com.ecommerce.inventory_service.domain.model.Inventory;

public class InventoryPersistenceMapper {

  public static Inventory toDomain(InventoryJpaEntity entity) {
    if (entity == null) {
      return null;
    }
    return Inventory.builder()
        .id(entity.getId())
        .productId(entity.getProductId())
        .quantity(entity.getQuantity())
        .build();
  }

  public static InventoryJpaEntity toJpaEntity(Inventory domain) {
    if (domain == null) {
      return null;
    }
    return InventoryJpaEntity.builder()
        .id(domain.getId())
        .productId(domain.getProductId())
        .quantity(domain.getQuantity())
        .build();
  }
}
