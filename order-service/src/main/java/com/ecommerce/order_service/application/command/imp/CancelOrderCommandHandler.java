package com.ecommerce.order_service.application.command.imp;

import com.ecommerce.order_service.application.command.interfaces.CommandHandler;
import com.ecommerce.order_service.application.command.dtos.CancelOrderCommand;
import com.ecommerce.order_service.application.exception.imp.OrderApplicationException;
import com.ecommerce.order_service.application.port.interfaces.OrderRepository;
import com.ecommerce.order_service.domain.model.Order;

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
                () -> new OrderApplicationException("Order not found: " + command.orderId()));

    order.cancel();
    return orderRepository.save(order);
  }
}
