package com.ecommerce.order_service.application.command;

import com.ecommerce.order_service.application.exception.OrderApplicationException;
import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.domain.repository.OrderRepository;

public class CompleteOrderCommandHandler implements CommandHandler<CompleteOrderCommand, Order> {

  private final OrderRepository orderRepository;

  public CompleteOrderCommandHandler(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  public Order handle(CompleteOrderCommand command) {
    Order order =
        orderRepository
            .findById(command.orderId())
            .orElseThrow(
                () ->
                    new OrderApplicationException(
                        "Order not found: " + command.orderId()));

    order.complete();
    return orderRepository.save(order);
  }
}
