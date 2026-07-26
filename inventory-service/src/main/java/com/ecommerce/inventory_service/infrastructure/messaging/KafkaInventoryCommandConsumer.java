package com.ecommerce.inventory_service.infrastructure.messaging;

import com.ecommerce.common.command.CheckInventoryCommand;
import com.ecommerce.common.command.DeductInventoryCommand;
import com.ecommerce.common.command.RefundInventoryCommand;
import com.ecommerce.common.outbox.OutboxStatus;
import com.ecommerce.common.reply.InventoryReplyEvent;
import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import com.ecommerce.inventory_service.infrastructure.persistence.InboxMessageJpaEntity;
import com.ecommerce.inventory_service.infrastructure.persistence.InboxRepository;
import com.ecommerce.inventory_service.infrastructure.persistence.OutboxMessageJpaEntity;
import com.ecommerce.inventory_service.infrastructure.persistence.OutboxRepository;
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
public class KafkaInventoryCommandConsumer {

  private final CommandHandler<
          com.ecommerce.inventory_service.application.command.dtos.CheckInventoryCommand, Void>
      checkInventoryCommandHandler;
  private final CommandHandler<
          com.ecommerce.inventory_service.application.command.dtos.DeductInventoryCommand, Void>
      deductInventoryCommandHandler;
  private final CommandHandler<
          com.ecommerce.inventory_service.application.command.dtos.RefundInventoryCommand, Void>
      refundInventoryCommandHandler;
  private final OutboxRepository outboxRepository;
  private final InboxRepository inboxRepository;
  private final ObjectMapper objectMapper;

  @KafkaListener(topics = "inventory-check-commands-topic", groupId = "inventory-service-group")
  @Transactional
  public void consumeCheckInventoryCommand(CheckInventoryCommand command) {
    String messageId =
        command.getMessageId() != null ? command.getMessageId() : UUID.randomUUID().toString();
    if (inboxRepository.existsById(messageId)) {
      log.warn("Duplicate CheckInventoryCommand detected (ID: {}), skipping.", messageId);
      return;
    }

    handleCheckInventory(command);
    inboxRepository.save(
        new InboxMessageJpaEntity(
            messageId, "consumeCheckInventoryCommand", LocalDateTime.now()));
  }

  @KafkaListener(topics = "inventory-deduct-commands-topic", groupId = "inventory-service-group")
  @Transactional
  public void consumeDeductInventoryCommand(DeductInventoryCommand command) {
    String messageId =
        command.getMessageId() != null ? command.getMessageId() : UUID.randomUUID().toString();
    if (inboxRepository.existsById(messageId)) {
      log.warn("Duplicate DeductInventoryCommand detected (ID: {}), skipping.", messageId);
      return;
    }

    handleDeductInventory(command);
    inboxRepository.save(
        new InboxMessageJpaEntity(
            messageId, "consumeDeductInventoryCommand", LocalDateTime.now()));
  }

  @KafkaListener(topics = "inventory-refund-commands-topic", groupId = "inventory-service-group")
  @Transactional
  public void consumeRefundInventoryCommand(RefundInventoryCommand command) {
    String messageId =
        command.getMessageId() != null ? command.getMessageId() : UUID.randomUUID().toString();
    if (inboxRepository.existsById(messageId)) {
      log.warn("Duplicate RefundInventoryCommand detected (ID: {}), skipping.", messageId);
      return;
    }

    handleRefundInventory(command);
    inboxRepository.save(
        new InboxMessageJpaEntity(
            messageId, "consumeRefundInventoryCommand", LocalDateTime.now()));
  }

  private void handleCheckInventory(CheckInventoryCommand command) {
    log.info("Received CheckInventoryCommand for order: {}", command.getOrderId());
    try {
      checkInventoryCommandHandler.handle(
          new com.ecommerce.inventory_service.application.command.dtos.CheckInventoryCommand(
              command.getItems()));
      log.info("Stock successfully checked for order: {}", command.getOrderId());

      InventoryReplyEvent response =
          new InventoryReplyEvent(
              command.getOrderId(), "SUCCESS", "Stock checked successfully", "CHECK");
      saveReplyToOutbox(command.getOrderId(), response);
    } catch (Exception e) {
      log.error("Failed to check stock for order: {}", command.getOrderId(), e);
      InventoryReplyEvent response =
          new InventoryReplyEvent(command.getOrderId(), "FAILED", e.getMessage(), "CHECK");
      saveReplyToOutbox(command.getOrderId(), response);
    }
  }

  private void handleDeductInventory(DeductInventoryCommand command) {
    log.info("Received DeductInventoryCommand for order: {}", command.getOrderId());
    try {
      deductInventoryCommandHandler.handle(
          new com.ecommerce.inventory_service.application.command.dtos.DeductInventoryCommand(
              command.getItems()));
      log.info("Stock successfully deducted for order: {}", command.getOrderId());

      InventoryReplyEvent response =
          new InventoryReplyEvent(
              command.getOrderId(), "SUCCESS", "Stock deducted successfully", "DEDUCT");
      saveReplyToOutbox(command.getOrderId(), response);
    } catch (Exception e) {
      log.error("Failed to deduct stock for order: {}", command.getOrderId(), e);
      InventoryReplyEvent response =
          new InventoryReplyEvent(command.getOrderId(), "FAILED", e.getMessage(), "DEDUCT");
      saveReplyToOutbox(command.getOrderId(), response);
    }
  }

  private void handleRefundInventory(RefundInventoryCommand command) {
    log.info("Received RefundInventoryCommand for order: {}", command.getOrderId());
    try {
      refundInventoryCommandHandler.handle(
          new com.ecommerce.inventory_service.application.command.dtos.RefundInventoryCommand(
              command.getItems()));
      log.info("Stock successfully refunded/rolled back for order: {}", command.getOrderId());
    } catch (Exception e) {
      log.error("Failed to refund/rollback stock for order: {}", command.getOrderId(), e);
    }
  }

  private void saveReplyToOutbox(String orderId, InventoryReplyEvent reply) {
    try {
      OutboxMessageJpaEntity outbox =
          OutboxMessageJpaEntity.builder()
              .id(UUID.randomUUID().toString())
              .aggregateType("INVENTORY")
              .aggregateId(orderId)
              .eventType(InventoryReplyEvent.class.getName())
              .topic("inventory-replies-topic")
              .payload(objectMapper.writeValueAsString(reply))
              .status(OutboxStatus.PENDING)
              .createdAt(LocalDateTime.now())
              .build();
      outboxRepository.save(outbox);
    } catch (Exception e) {
      throw new RuntimeException("Failed to serialize inventory reply event", e);
    }
  }
}
