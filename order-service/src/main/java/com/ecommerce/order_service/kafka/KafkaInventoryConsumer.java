package com.ecommerce.order_service.kafka;

import com.ecommerce.common.event.InventoryProcessedEvent;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderStatus;
import com.ecommerce.order_service.repository.OrderRepository;
import com.ecommerce.order_service.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaInventoryConsumer {

  private final OrderRepository orderRepository;
  private final PaymentService paymentService;

  @KafkaListener(topics = "inventory-processed-topic", groupId = "order-service-group")
  @Transactional
  public void consumeInventoryProcessedEvent(InventoryProcessedEvent event) {
    log.info(
        "Received InventoryProcessedEvent for order: {} with status: {}",
        event.getOrderId(),
        event.getStatus());

    Order order = orderRepository.findById(event.getOrderId()).orElse(null);
    if (order == null) {
      log.error("Order not found: {}", event.getOrderId());
      return;
    }

    if ("SUCCESS".equals(event.getStatus())) {
      try {
        paymentService.processPayment(order.getId(), order.getCustomerId(), order.getTotalAmount());
        order.setStatus(OrderStatus.COMPLETED);
        log.info("Order {} COMPLETED successfully", order.getId());
      } catch (Exception e) {
        log.error("Payment failed for order {}", order.getId(), e);
        order.setStatus(OrderStatus.CANCELLED);
      }
    } else {
      order.setStatus(OrderStatus.CANCELLED);
      log.info("Order {} CANCELLED due to inventory failure", order.getId());
    }

    orderRepository.save(order);
  }
}
