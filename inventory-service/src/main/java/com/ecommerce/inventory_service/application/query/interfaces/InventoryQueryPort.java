package com.ecommerce.inventory_service.application.query.interfaces;

import com.ecommerce.inventory_service.application.query.dtos.InventoryResponse;
import java.util.List;

public interface InventoryQueryPort {
  InventoryResponse getStock(String productId);

  List<InventoryResponse> getStocks(List<String> productIds);
}
