package com.ecommerce.order_service.infrastructure.messaging;

import com.ecommerce.common.reply.InventoryReplyEvent;
import com.ecommerce.common.reply.PaymentReplyEvent;
import com.ecommerce.order_service.application.saga.interfaces.OrderSagaOrchestratorPort;
import com.ecommerce.order_service.application.saga.imp.OrderCreateSagaOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaSagaReplyConsumer {

  private final OrderSagaOrchestratorPort sagaOrchestrator;

  @KafkaListener(topics = "inventory-replies-topic", groupId = "order-service-group")
  public void consumeInventoryReplyEvent(InventoryReplyEvent event) {
    log.info(
        "Received InventoryReplyEvent for order {} (Step: {}, Status: {})",
        event.getOrderId(),
        event.getStep(),
        event.getStatus());
    if (sagaOrchestrator instanceof OrderCreateSagaOrchestrator orchestrator) {
      orchestrator.handleInventoryReply(
          event.getOrderId(), event.getStep(), event.getStatus(), event.getMessage());
    }
  }

  @KafkaListener(topics = "payment-replies-topic", groupId = "order-service-group")
  public void consumePaymentReplyEvent(PaymentReplyEvent event) {
    log.info(
        "Received PaymentReplyEvent for order {} (Status: {})",
        event.getOrderId(),
        event.getStatus());
    if (sagaOrchestrator instanceof OrderCreateSagaOrchestrator orchestrator) {
      orchestrator.handlePaymentReply(event.getOrderId(), event.getStatus(), event.getMessage());
    }
  }
}
