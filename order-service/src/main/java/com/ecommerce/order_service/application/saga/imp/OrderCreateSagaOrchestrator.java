package com.ecommerce.order_service.application.saga.imp;

import com.ecommerce.order_service.application.command.dtos.CancelOrderCommand;
import com.ecommerce.order_service.application.command.interfaces.CommandHandler;
import com.ecommerce.order_service.application.command.dtos.CompleteOrderCommand;
import com.ecommerce.order_service.application.port.dtos.InventoryItemInfo;
import com.ecommerce.order_service.application.saga.interfaces.OrderSagaOrchestratorPort;
import com.ecommerce.order_service.application.port.interfaces.SagaMessageProducerPort;
import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.application.port.interfaces.OrderRepository;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class OrderCreateSagaOrchestrator implements OrderSagaOrchestratorPort {

  private final OrderRepository orderRepository;
  private final SagaMessageProducerPort messageProducer;
  private final CommandHandler<CompleteOrderCommand, Order> completeOrderCommandHandler;
  private final CommandHandler<CancelOrderCommand, Order> cancelOrderCommandHandler;

  public OrderCreateSagaOrchestrator(
      OrderRepository orderRepository,
      SagaMessageProducerPort messageProducer,
      CommandHandler<CompleteOrderCommand, Order> completeOrderCommandHandler,
      CommandHandler<CancelOrderCommand, Order> cancelOrderCommandHandler) {
    this.orderRepository = orderRepository;
    this.messageProducer = messageProducer;
    this.completeOrderCommandHandler = completeOrderCommandHandler;
    this.cancelOrderCommandHandler = cancelOrderCommandHandler;
  }

  @Override
  @Transactional
  public void startSaga(Order order) {
    List<InventoryItemInfo> inventoryItems =
        order.getItems().stream()
            .map(item -> new InventoryItemInfo(item.getProductId(), item.getQuantity()))
            .toList();
    messageProducer.sendCheckInventoryCommand(order.getId(), inventoryItems);
  }

  @Transactional
  public void handleInventoryReply(String orderId, String step, String status, String message) {
    Order order = orderRepository.findById(orderId).orElse(null);
    if (order == null) {
      return;
    }

    if ("CHECK".equals(step)) {
      if ("SUCCESS".equals(status)) {
        messageProducer.sendProcessPaymentCommand(
            order.getId(), order.getCustomerId(), order.getTotalAmount());
      } else {
        cancelOrderCommandHandler.handle(
            new CancelOrderCommand(order.getId(), "Inventory check failed: " + message));
      }
    } else if ("DEDUCT".equals(step)) {
      if ("SUCCESS".equals(status)) {
        completeOrderCommandHandler.handle(new CompleteOrderCommand(order.getId()));
        messageProducer.sendSendEmailNotificationCommand(order.getId(), order.getCustomerId());
      } else {
        cancelOrderCommandHandler.handle(
            new CancelOrderCommand(order.getId(), "Inventory deduct failed: " + message));
      }
    }
  }

  @Transactional
  public void handlePaymentReply(String orderId, String status, String message) {
    Order order = orderRepository.findById(orderId).orElse(null);
    if (order == null) {
      return;
    }

    if ("SUCCESS".equals(status)) {
      List<InventoryItemInfo> inventoryItems =
          order.getItems().stream()
              .map(item -> new InventoryItemInfo(item.getProductId(), item.getQuantity()))
              .toList();
      messageProducer.sendDeductInventoryCommand(order.getId(), inventoryItems);
    } else {
      cancelOrderCommandHandler.handle(
          new CancelOrderCommand(order.getId(), "Payment failed: " + message));
      List<InventoryItemInfo> inventoryItems =
          order.getItems().stream()
              .map(item -> new InventoryItemInfo(item.getProductId(), item.getQuantity()))
              .toList();
      messageProducer.sendRefundInventoryCommand(order.getId(), inventoryItems);
    }
  }
}
