package com.ecommerce.product_service.application.port.interfaces;

import java.util.List;
import java.util.Map;

public interface InventoryClientPort {
  Integer getInventoryStock(String productId);

  void updateInventoryStock(String productId, Integer quantity);

  Map<String, Integer> getBulkInventoryStock(List<String> productIds);
}
