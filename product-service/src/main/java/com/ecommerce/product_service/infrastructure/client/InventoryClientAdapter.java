package com.ecommerce.product_service.infrastructure.client;

import com.ecommerce.product_service.application.port.interfaces.InventoryClientPort;
import com.ecommerce.product_service.exception.AppException;
import com.ecommerce.product_service.exception.ErrorCode;
import com.ecommerce.product_service.infrastructure.client.dto.ApiResponse;
import com.ecommerce.product_service.infrastructure.client.dto.InventoryResponse;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryClientAdapter implements InventoryClientPort {

  private final InventoryClient inventoryClient;

  @Override
  public Integer getInventoryStock(String productId) {
    try {
      ApiResponse<InventoryResponse> response = inventoryClient.getInventoryStock(productId);
      if (response != null && response.getData() != null) {
        return response.getData().getQuantity();
      }
      return 0;
    } catch (Exception e) {
      log.error("Error fetching stock for product {} from inventory-service", productId, e);
      return 0;
    }
  }

  @Override
  public void updateInventoryStock(String productId, Integer quantity) {
    try {
      inventoryClient.updateInventoryStock(productId, quantity);
      log.info("Successfully updated stock for product {} to {}", productId, quantity);
    } catch (Exception e) {
      log.error(
          "Error updating stock for product {} to {} in inventory-service", productId, quantity, e);
      throw new AppException(ErrorCode.INVENTORY_SERVICE_ERROR);
    }
  }

  @Override
  public Map<String, Integer> getBulkInventoryStock(List<String> productIds) {
    try {
      ApiResponse<List<InventoryResponse>> response =
          inventoryClient.getBulkInventoryStock(productIds);
      if (response != null && response.getData() != null) {
        return response.getData().stream()
            .collect(
                Collectors.toMap(
                    InventoryResponse::getProductId,
                    InventoryResponse::getQuantity,
                    (q1, q2) -> q1));
      }
      return Collections.emptyMap();
    } catch (Exception e) {
      log.error("Error fetching bulk stock from inventory-service for products: {}", productIds, e);
      return Collections.emptyMap();
    }
  }
}
