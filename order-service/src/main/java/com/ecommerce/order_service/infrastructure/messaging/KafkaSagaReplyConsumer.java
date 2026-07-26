package com.ecommerce.order_service.infrastructure.messaging;

import com.ecommerce.common.reply.InventoryReplyEvent;
import com.ecommerce.common.reply.PaymentReplyEvent;
import com.ecommerce.order_service.application.saga.imp.OrderCreateSagaOrchestrator;
import com.ecommerce.order_service.application.saga.interfaces.OrderSagaOrchestratorPort;
import com.ecommerce.order_service.infrastructure.persistence.InboxMessageJpaEntity;
import com.ecommerce.order_service.infrastructure.persistence.InboxRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaSagaReplyConsumer {

  private final OrderSagaOrchestratorPort sagaOrchestrator;
  private final InboxRepository inboxRepository;

  @KafkaListener(topics = "inventory-replies-topic", groupId = "order-service-group")
  @Transactional
  public void consumeInventoryReplyEvent(InventoryReplyEvent event) {
    String messageId =
        event.getMessageId() != null ? event.getMessageId() : UUID.randomUUID().toString();
    if (inboxRepository.existsById(messageId)) {
      log.warn("Duplicate InventoryReplyEvent detected (ID: {}), skipping processing.", messageId);
      return;
    }

    log.info(
        "Received InventoryReplyEvent for order {} (Step: {}, Status: {})",
        event.getOrderId(),
        event.getStep(),
        event.getStatus());
    if (sagaOrchestrator instanceof OrderCreateSagaOrchestrator orchestrator) {
      orchestrator.handleInventoryReply(
          event.getOrderId(), event.getStep(), event.getStatus(), event.getMessage());
    }

    inboxRepository.save(
        new InboxMessageJpaEntity(
            messageId, "consumeInventoryReplyEvent", LocalDateTime.now()));
  }

  @KafkaListener(topics = "payment-replies-topic", groupId = "order-service-group")
  @Transactional
  public void consumePaymentReplyEvent(PaymentReplyEvent event) {
    String messageId =
        event.getMessageId() != null ? event.getMessageId() : UUID.randomUUID().toString();
    if (inboxRepository.existsById(messageId)) {
      log.warn("Duplicate PaymentReplyEvent detected (ID: {}), skipping processing.", messageId);
      return;
    }

    log.info(
        "Received PaymentReplyEvent for order {} (Status: {})",
        event.getOrderId(),
        event.getStatus());
    if (sagaOrchestrator instanceof OrderCreateSagaOrchestrator orchestrator) {
      orchestrator.handlePaymentReply(event.getOrderId(), event.getStatus(), event.getMessage());
    }

    inboxRepository.save(
        new InboxMessageJpaEntity(messageId, "consumePaymentReplyEvent", LocalDateTime.now()));
  }
}
