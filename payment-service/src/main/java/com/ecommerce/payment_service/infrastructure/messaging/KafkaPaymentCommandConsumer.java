package com.ecommerce.payment_service.infrastructure.messaging;

import com.ecommerce.common.command.ProcessPaymentCommand;
import com.ecommerce.common.outbox.OutboxStatus;
import com.ecommerce.common.reply.PaymentReplyEvent;
import com.ecommerce.payment_service.application.command.interfaces.CommandHandler;
import com.ecommerce.payment_service.infrastructure.persistence.InboxMessageJpaEntity;
import com.ecommerce.payment_service.infrastructure.persistence.InboxRepository;
import com.ecommerce.payment_service.infrastructure.persistence.OutboxMessageJpaEntity;
import com.ecommerce.payment_service.infrastructure.persistence.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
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
public class KafkaPaymentCommandConsumer {

  private final CommandHandler<
          com.ecommerce.payment_service.application.command.dtos.ProcessPaymentCommand, Void>
      processPaymentCommandHandler;
  private final OutboxRepository outboxRepository;
  private final InboxRepository inboxRepository;
  private final ObjectMapper objectMapper;

  @KafkaListener(topics = "payment-commands-topic", groupId = "payment-service-group")
  @Transactional
  public void consumeProcessPaymentCommand(ProcessPaymentCommand command) {
    String messageId =
        command.getMessageId() != null ? command.getMessageId() : UUID.randomUUID().toString();
    if (inboxRepository.existsById(messageId)) {
      log.warn("Duplicate ProcessPaymentCommand detected (ID: {}), skipping.", messageId);
      return;
    }

    log.info("Received ProcessPaymentCommand for order: {}", command.getOrderId());
    try {
      processPaymentCommandHandler.handle(
          new com.ecommerce.payment_service.application.command.dtos.ProcessPaymentCommand(
              command.getOrderId(), command.getCustomerId(), command.getAmount()));
      log.info("Payment successfully processed for order: {}", command.getOrderId());

      PaymentReplyEvent response =
          new PaymentReplyEvent(command.getOrderId(), "SUCCESS", "Payment processed successfully");
      saveReplyToOutbox(command.getOrderId(), response);
    } catch (Exception e) {
      log.error("Failed to process payment for order: {}", command.getOrderId(), e);
      PaymentReplyEvent response =
          new PaymentReplyEvent(command.getOrderId(), "FAILED", e.getMessage());
      saveReplyToOutbox(command.getOrderId(), response);
    }

    inboxRepository.save(
        new InboxMessageJpaEntity(
            messageId, "consumeProcessPaymentCommand", LocalDateTime.now()));
  }

  private void saveReplyToOutbox(String orderId, PaymentReplyEvent reply) {
    try {
      OutboxMessageJpaEntity outbox =
          OutboxMessageJpaEntity.builder()
              .id(UUID.randomUUID().toString())
              .aggregateType("PAYMENT")
              .aggregateId(orderId)
              .eventType(PaymentReplyEvent.class.getName())
              .topic("payment-replies-topic")
              .payload(objectMapper.writeValueAsString(reply))
              .status(OutboxStatus.PENDING)
              .createdAt(LocalDateTime.now())
              .build();
      outboxRepository.save(outbox);
    } catch (Exception e) {
      throw new RuntimeException("Failed to serialize payment reply event", e);
    }
  }
}
