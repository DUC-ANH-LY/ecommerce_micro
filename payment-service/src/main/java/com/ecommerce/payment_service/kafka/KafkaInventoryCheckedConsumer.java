package com.ecommerce.payment_service.kafka;

import com.ecommerce.common.event.InventoryCheckedEvent;
import com.ecommerce.common.event.PaymentProcessedEvent;
import com.ecommerce.payment_service.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaInventoryCheckedConsumer {

  private final PaymentService paymentService;
  private final KafkaTemplate<String, Object> kafkaTemplate;

  @KafkaListener(topics = "inventory-checked-topic", groupId = "payment-service-group")
  public void consumeInventoryCheckedEvent(InventoryCheckedEvent event) {
    log.info("Received InventoryCheckedEvent for order: {}", event.getOrderId());

    if ("SUCCESS".equals(event.getStatus())) {
      try {
        paymentService.processPayment(
            event.getOrderId(), event.getCustomerId(), event.getTotalAmount());
        log.info("Payment successfully processed for order: {}", event.getOrderId());

        PaymentProcessedEvent response =
            new PaymentProcessedEvent(
                event.getOrderId(), event.getItems(), "SUCCESS", "Payment processed successfully");
        kafkaTemplate.send("payment-processed-topic", response);
      } catch (Exception e) {
        log.error("Failed to process payment for order: {}", event.getOrderId(), e);
        PaymentProcessedEvent response =
            new PaymentProcessedEvent(
                event.getOrderId(), event.getItems(), "FAILED", e.getMessage());
        kafkaTemplate.send("payment-processed-topic", response);
      }
    } else {
      log.error("Inventory check failed for order: {}", event.getOrderId());
      PaymentProcessedEvent response =
          new PaymentProcessedEvent(
              event.getOrderId(), event.getItems(), "FAILED", event.getMessage());
      kafkaTemplate.send("payment-processed-topic", response);
    }
  }
}
