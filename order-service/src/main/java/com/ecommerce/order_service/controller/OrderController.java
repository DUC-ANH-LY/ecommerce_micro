package com.ecommerce.order_service.controller;

import com.ecommerce.order_service.dto.request.OrderRequest;
import com.ecommerce.order_service.dto.response.ApiResponse;
import com.ecommerce.order_service.dto.response.OrderResponse;
import com.ecommerce.order_service.entity.OrderStatus;
import com.ecommerce.order_service.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Order", description = "Endpoints for managing orders")
public class OrderController {

  private final OrderService orderService;

  @PostMapping
  @Operation(
      summary = "Create a new order",
      description = "Creates a new order with the specified items and customer information")
  public ApiResponse<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
    return ApiResponse.success(OrderResponse.fromEntity(orderService.createOrder(request)));
  }

  @GetMapping("/{id}")
  @Operation(
      summary = "Get order by ID",
      description = "Retrieves details of a specific order using its unique ID")
  public ApiResponse<OrderResponse> getOrderById(@PathVariable String id) {
    return ApiResponse.success(OrderResponse.fromEntity(orderService.getOrderById(id)));
  }

  @GetMapping
  @Operation(
      summary = "Get all orders",
      description = "Retrieves a paginated list of all orders in the system")
  public ApiResponse<Page<OrderResponse>> getOrders(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    Page<OrderResponse> orders = orderService.getOrders(page, size).map(OrderResponse::fromEntity);
    return ApiResponse.success(orders);
  }

  @PutMapping("/{id}/status")
  @Operation(
      summary = "Update order status",
      description = "Updates the status of an existing order")
  public ApiResponse<OrderResponse> updateOrderStatus(
      @PathVariable String id, @RequestParam OrderStatus status) {
    return ApiResponse.success(
        OrderResponse.fromEntity(orderService.updateOrderStatus(id, status)));
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "Delete order", description = "Deletes an order from the database by its ID")
  public ApiResponse<Void> deleteOrder(@PathVariable String id) {
    orderService.deleteOrder(id);
    return ApiResponse.success(null, "Order deleted successfully");
  }
}
