package com.ecommerce.order_service.application.command.imp;

import com.ecommerce.order_service.application.command.interfaces.CommandHandler;
import com.ecommerce.order_service.application.command.dtos.CompleteOrderCommand;
import com.ecommerce.order_service.application.exception.imp.OrderApplicationException;
import com.ecommerce.order_service.application.port.interfaces.OrderRepository;
import com.ecommerce.order_service.domain.model.Order;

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
                () -> new OrderApplicationException("Order not found: " + command.orderId()));

    order.complete();
    return orderRepository.save(order);
  }
}
