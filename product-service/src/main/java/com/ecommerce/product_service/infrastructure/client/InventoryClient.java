package com.ecommerce.product_service.infrastructure.client;

import com.ecommerce.product_service.infrastructure.client.dto.ApiResponse;
import com.ecommerce.product_service.infrastructure.client.dto.InventoryResponse;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

  @PutMapping("/api/inventory/{productId}")
  void updateInventoryStock(
      @PathVariable("productId") String productId, @RequestParam("quantity") Integer quantity);

  @GetMapping("/api/inventory/{productId}")
  ApiResponse<InventoryResponse> getInventoryStock(@PathVariable("productId") String productId);

  @GetMapping("/api/inventory/bulk")
  ApiResponse<List<InventoryResponse>> getBulkInventoryStock(
      @RequestParam("productIds") List<String> productIds);
}
