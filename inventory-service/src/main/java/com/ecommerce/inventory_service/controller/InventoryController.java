package com.ecommerce.inventory_service.controller;

import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.inventory_service.dto.response.ApiResponse;
import com.ecommerce.inventory_service.dto.response.InventoryResponse;
import com.ecommerce.inventory_service.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Tag(name = "Inventory", description = "Endpoints for managing product stock levels")
public class InventoryController {

  private final InventoryService inventoryService;

  @PostMapping("/check-and-deduct")
  @Operation(
      summary = "Check and deduct stock",
      description =
          "Verifies stock availability and deducts quantities atomically. Rollbacks if any item is unavailable.")
  public ApiResponse<Void> checkAndDeduct(@Valid @RequestBody List<InventoryItemRequest> items) {
    inventoryService.checkAndDeduct(items);
    return ApiResponse.success(null, "Inventory deducted successfully");
  }

  @PostMapping("/check")
  @Operation(
      summary = "Check stock availability",
      description = "Verifies stock availability without deducting quantities.")
  public ApiResponse<Void> check(@Valid @RequestBody List<InventoryItemRequest> items) {
    inventoryService.check(items);
    return ApiResponse.success(null, "Inventory is available");
  }

  @PostMapping("/deduct")
  @Operation(
      summary = "Deduct stock quantity",
      description =
          "Deducts stock quantities after check has passed. Must be executed as part of Saga orchestration.")
  public ApiResponse<Void> deduct(@Valid @RequestBody List<InventoryItemRequest> items) {
    inventoryService.deduct(items);
    return ApiResponse.success(null, "Inventory deducted successfully");
  }

  @PostMapping("/refund")
  @Operation(
      summary = "Refund stock",
      description =
          "Adds back quantities of product stock (compensating transaction for cancelled/failed orders).")
  public ApiResponse<Void> refund(@Valid @RequestBody List<InventoryItemRequest> items) {
    inventoryService.refund(items);
    return ApiResponse.success(null, "Inventory refunded successfully");
  }

  @PutMapping("/{productId}")
  @Operation(
      summary = "Update product stock quantity",
      description = "Initializes or overrides the stock level for a specific product ID.")
  public ApiResponse<Void> updateStock(
      @PathVariable String productId, @RequestParam Integer quantity) {
    inventoryService.updateStock(productId, quantity);
    return ApiResponse.success(null, "Stock updated successfully");
  }

  @GetMapping("/{productId}")
  @Operation(
      summary = "Get product stock",
      description = "Retrieves current available quantity for a product ID.")
  public ApiResponse<InventoryResponse> getStock(@PathVariable String productId) {
    return ApiResponse.success(inventoryService.getStock(productId));
  }

  @GetMapping("/bulk")
  @Operation(
      summary = "Get stock for multiple products",
      description =
          "Retrieves stock quantities for a list of product IDs in a single batch request.")
  public ApiResponse<List<InventoryResponse>> getStocks(@RequestParam List<String> productIds) {
    return ApiResponse.success(inventoryService.getStocks(productIds));
  }
}
