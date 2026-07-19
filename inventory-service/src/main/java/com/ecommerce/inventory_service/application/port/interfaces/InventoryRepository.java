package com.ecommerce.inventory_service.application.port.interfaces;

import com.ecommerce.inventory_service.domain.model.Inventory;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository {
  Inventory save(Inventory inventory);

  Optional<Inventory> findByProductId(String productId);

  Optional<Inventory> findByProductIdWithLock(String productId);

  List<Inventory> findByProductIdIn(List<String> productIds);
}
