package com.ecommerce.order_service.application.command.imp;

import com.ecommerce.order_service.application.command.interfaces.CommandHandler;
import com.ecommerce.order_service.application.command.dtos.DeleteOrderCommand;
import com.ecommerce.order_service.application.exception.imp.OrderApplicationException;
import com.ecommerce.order_service.application.port.interfaces.OrderRepository;
import com.ecommerce.order_service.domain.model.Order;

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
                () -> new OrderApplicationException("Order not found: " + command.orderId()));
    orderRepository.delete(order);
    return null;
  }
}
