package com.ecommerce.order_service.infrastructure.web;

import com.ecommerce.order_service.application.command.*;
import com.ecommerce.order_service.application.dto.OrderItemResponse;
import com.ecommerce.order_service.application.dto.OrderResponse;
import com.ecommerce.order_service.application.dto.PagedResult;
import com.ecommerce.order_service.application.query.GetOrderByIdQuery;
import com.ecommerce.order_service.application.query.GetOrderByIdQueryHandler;
import com.ecommerce.order_service.application.query.GetOrdersQuery;
import com.ecommerce.order_service.application.query.GetOrdersQueryHandler;
import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.domain.model.OrderStatus;
import com.ecommerce.order_service.infrastructure.web.dto.request.OrderRequest;
import com.ecommerce.order_service.infrastructure.web.dto.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Order", description = "Endpoints for managing orders")
public class OrderController {

  private final CommandHandler<CreateOrderCommand, Order> createOrderCommandHandler;
  private final CommandHandler<CompleteOrderCommand, Order> completeOrderCommandHandler;
  private final CommandHandler<CancelOrderCommand, Order> cancelOrderCommandHandler;
  private final CommandHandler<DeleteOrderCommand, Void> deleteOrderCommandHandler;
  private final GetOrderByIdQueryHandler getOrderByIdQueryHandler;
  private final GetOrdersQueryHandler getOrdersQueryHandler;

  @PostMapping
  @Operation(
      summary = "Create a new order",
      description = "Creates a new order with the specified items and customer information")
  public ApiResponse<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
    List<CreateOrderCommand.OrderItemCommand> items =
        request.getItems().stream()
            .map(
                item ->
                    new CreateOrderCommand.OrderItemCommand(
                        item.getProductId(), item.getQuantity()))
            .toList();
    CreateOrderCommand command = new CreateOrderCommand(request.getCustomerId(), items);
    Order order = createOrderCommandHandler.handle(command);
    return ApiResponse.success(toResponseDto(order));
  }

  @GetMapping("/{id}")
  @Operation(
      summary = "Get order by ID",
      description = "Retrieves details of a specific order using its unique ID")
  public ApiResponse<OrderResponse> getOrderById(@PathVariable String id) {
    OrderResponse response = getOrderByIdQueryHandler.handle(new GetOrderByIdQuery(id));
    return ApiResponse.success(response);
  }

  @GetMapping
  @Operation(
      summary = "Get all orders",
      description = "Retrieves a paginated list of all orders in the system")
  public ApiResponse<Page<OrderResponse>> getOrders(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    PagedResult<OrderResponse> result =
        getOrdersQueryHandler.handle(new GetOrdersQuery(page, size));
    Page<OrderResponse> springPage =
        new PageImpl<>(
            result.content(),
            PageRequest.of(result.pageNumber(), result.pageSize()),
            result.totalElements());
    return ApiResponse.success(springPage);
  }

  @PutMapping("/{id}/status")
  @Operation(
      summary = "Update order status",
      description = "Updates the status of an existing order")
  public ApiResponse<OrderResponse> updateOrderStatus(
      @PathVariable String id, @RequestParam OrderStatus status) {
    Order order;
    if (status == OrderStatus.COMPLETED) {
      order = completeOrderCommandHandler.handle(new CompleteOrderCommand(id));
    } else if (status == OrderStatus.CANCELLED) {
      order =
          cancelOrderCommandHandler.handle(new CancelOrderCommand(id, "Manually updated via API"));
    } else {
      throw new IllegalArgumentException("Unsupported status transition");
    }

    return ApiResponse.success(toResponseDto(order));
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "Delete order", description = "Deletes an order from the database by its ID")
  public ApiResponse<Void> deleteOrder(@PathVariable String id) {
    deleteOrderCommandHandler.handle(new DeleteOrderCommand(id));
    return ApiResponse.success(null, "Order deleted successfully");
  }

  private OrderResponse toResponseDto(Order order) {
    List<OrderItemResponse> items =
        order.getItems().stream()
            .map(
                item ->
                    new OrderItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getPrice()))
            .toList();
    return new OrderResponse(
        order.getId(),
        order.getCustomerId(),
        items,
        order.getTotalAmount(),
        order.getStatus(),
        order.getCreatedAt(),
        order.getUpdatedAt());
  }
}
