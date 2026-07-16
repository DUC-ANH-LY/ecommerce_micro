package com.ecommerce.order_service.application.command;

import com.ecommerce.order_service.application.exception.OrderApplicationException;
import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.domain.repository.OrderRepository;

public class CancelOrderCommandHandler implements CommandHandler<CancelOrderCommand, Order> {

  private final OrderRepository orderRepository;

  public CancelOrderCommandHandler(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  public Order handle(CancelOrderCommand command) {
    Order order =
        orderRepository
            .findById(command.orderId())
            .orElseThrow(
                () ->
                    new OrderApplicationException(
                        "Order not found: " + command.orderId()));

    order.cancel();
    return orderRepository.save(order);
  }
}
