package com.ecommerce.order_service.application.command;

import com.ecommerce.order_service.application.exception.OrderApplicationException;
import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.domain.repository.OrderRepository;

public class DeleteOrderCommandHandler implements CommandHandler<DeleteOrderCommand, Void> {

  private final OrderRepository orderRepository;

  public DeleteOrderCommandHandler(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  public Void handle(DeleteOrderCommand command) {
    Order order =
        orderRepository
            .findById(command.orderId())
            .orElseThrow(
                () ->
                    new OrderApplicationException(
                        "Order not found: " + command.orderId()));
    orderRepository.delete(order);
    return null;
  }
}
