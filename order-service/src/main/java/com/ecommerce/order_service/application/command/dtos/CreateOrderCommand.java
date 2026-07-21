package com.ecommerce.order_service.application.command.dtos;

import java.util.List;

public record CreateOrderCommand(String customerId, List<OrderItemCommand> items) {
  public record OrderItemCommand(String productId, int quantity) {}
}
