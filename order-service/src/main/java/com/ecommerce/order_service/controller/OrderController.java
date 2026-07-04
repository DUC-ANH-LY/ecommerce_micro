package com.ecommerce.order_service.controller;

import com.ecommerce.order_service.dto.request.OrderRequest;
import com.ecommerce.order_service.dto.response.ApiResponse;
import com.ecommerce.order_service.dto.response.OrderResponse;
import com.ecommerce.order_service.entity.OrderStatus;
import com.ecommerce.order_service.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

  private final OrderService orderService;

  @PostMapping
  public ApiResponse<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
    return ApiResponse.success(OrderResponse.fromEntity(orderService.createOrder(request)));
  }

  @GetMapping("/{id}")
  public ApiResponse<OrderResponse> getOrderById(@PathVariable String id) {
    return ApiResponse.success(OrderResponse.fromEntity(orderService.getOrderById(id)));
  }

  @GetMapping
  public ApiResponse<Page<OrderResponse>> getOrders(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    Page<OrderResponse> orders = orderService.getOrders(page, size).map(OrderResponse::fromEntity);
    return ApiResponse.success(orders);
  }

  @PutMapping("/{id}/status")
  public ApiResponse<OrderResponse> updateOrderStatus(
      @PathVariable String id, @RequestParam OrderStatus status) {
    return ApiResponse.success(
        OrderResponse.fromEntity(orderService.updateOrderStatus(id, status)));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> deleteOrder(@PathVariable String id) {
    orderService.deleteOrder(id);
    return ApiResponse.success(null, "Order deleted successfully");
  }
}
