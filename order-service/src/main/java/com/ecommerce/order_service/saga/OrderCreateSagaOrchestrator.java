package com.ecommerce.order_service.saga;

import com.ecommerce.common.command.CheckInventoryCommand;
import com.ecommerce.common.command.DeductInventoryCommand;
import com.ecommerce.common.command.ProcessPaymentCommand;
import com.ecommerce.common.command.SendEmailNotificationCommand;
import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.common.reply.InventoryReplyEvent;
import com.ecommerce.common.reply.PaymentReplyEvent;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderStatus;
import com.ecommerce.order_service.repository.OrderRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderCreateSagaOrchestrator {

  private final OrderRepository orderRepository;
  private final KafkaTemplate<String, Object> kafkaTemplate;

  @Transactional
  public void startSaga(Order order, List<InventoryItemRequest> inventoryItems) {
    log.info("Starting saga for order: {}", order.getId());
    CheckInventoryCommand command = new CheckInventoryCommand(order.getId(), inventoryItems);
    kafkaTemplate.send("inventory-check-commands-topic", command);
  }

  @Transactional
  public void handleInventoryReply(InventoryReplyEvent reply) {
    log.info(
        "Received InventoryReplyEvent for order {} (Step: {}, Status: {})",
        reply.getOrderId(),
        reply.getStep(),
        reply.getStatus());

    Order order = orderRepository.findById(reply.getOrderId()).orElse(null);
    if (order == null) {
      log.error("Order not found: {}", reply.getOrderId());
      return;
    }

    if ("CHECK".equals(reply.getStep())) {
      if ("SUCCESS".equals(reply.getStatus())) {
        ProcessPaymentCommand command =
            new ProcessPaymentCommand(order.getId(), order.getCustomerId(), order.getTotalAmount());
        kafkaTemplate.send("payment-commands-topic", command);
      } else {
        cancelOrder(order, "Inventory check failed: " + reply.getMessage());
      }
    } else if ("DEDUCT".equals(reply.getStep())) {
      if ("SUCCESS".equals(reply.getStatus())) {
        completeOrder(order);
      } else {
        // Here we should theoretically refund payment since deduct failed
        // For simplicity we just cancel order now. In a real saga, we'd issue a
        // RefundPaymentCommand
        cancelOrder(order, "Inventory deduct failed: " + reply.getMessage());
      }
    }
  }

  @Transactional
  public void handlePaymentReply(PaymentReplyEvent reply) {
    log.info(
        "Received PaymentReplyEvent for order {} (Status: {})",
        reply.getOrderId(),
        reply.getStatus());

    Order order = orderRepository.findById(reply.getOrderId()).orElse(null);
    if (order == null) {
      log.error("Order not found: {}", reply.getOrderId());
      return;
    }

    if ("SUCCESS".equals(reply.getStatus())) {
      List<InventoryItemRequest> inventoryItems =
          order.getItems().stream()
              .map(item -> new InventoryItemRequest(item.getProductId(), item.getQuantity()))
              .toList();
      DeductInventoryCommand command = new DeductInventoryCommand(order.getId(), inventoryItems);
      kafkaTemplate.send("inventory-deduct-commands-topic", command);
    } else {
      cancelOrder(order, "Payment failed: " + reply.getMessage());
    }
  }

  private void completeOrder(Order order) {
    order.setStatus(OrderStatus.COMPLETED);
    orderRepository.save(order);
    log.info("Order {} COMPLETED successfully", order.getId());

    // Send Email Notification Command
    SendEmailNotificationCommand notificationCommand =
        new SendEmailNotificationCommand(order.getId(), order.getCustomerId());
    kafkaTemplate.send("notification-commands-topic", notificationCommand);
  }

  private void cancelOrder(Order order, String reason) {
    order.setStatus(OrderStatus.CANCELLED);
    orderRepository.save(order);
    log.info("Order {} CANCELLED. Reason: {}", order.getId(), reason);
  }
}
