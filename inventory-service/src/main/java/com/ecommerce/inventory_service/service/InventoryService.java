package com.ecommerce.inventory_service.service;

import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.inventory_service.dto.response.InventoryResponse;
import java.util.List;

public interface InventoryService {

  void checkAndDeduct(List<InventoryItemRequest> items);

  void check(List<InventoryItemRequest> items);

  void deduct(List<InventoryItemRequest> items);

  void refund(List<InventoryItemRequest> items);

  void updateStock(String productId, Integer quantity);

  InventoryResponse getStock(String productId);

  List<InventoryResponse> getStocks(List<String> productIds);
}
