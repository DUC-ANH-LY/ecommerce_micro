package com.ecommerce.order_service.infrastructure.messaging;

import com.ecommerce.common.command.CheckInventoryCommand;
import com.ecommerce.common.command.DeductInventoryCommand;
import com.ecommerce.common.command.ProcessPaymentCommand;
import com.ecommerce.common.command.RefundInventoryCommand;
import com.ecommerce.common.command.SendEmailNotificationCommand;
import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.common.outbox.OutboxStatus;
import com.ecommerce.order_service.application.port.dtos.InventoryItemInfo;
import com.ecommerce.order_service.application.port.interfaces.SagaMessageProducerPort;
import com.ecommerce.order_service.infrastructure.persistence.OutboxMessageJpaEntity;
import com.ecommerce.order_service.infrastructure.persistence.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class KafkaCommandProducer implements SagaMessageProducerPort {

  private final OutboxRepository outboxRepository;
  private final ObjectMapper objectMapper;

  @Override
  @Transactional
  public void sendCheckInventoryCommand(String orderId, List<InventoryItemInfo> items) {
    List<InventoryItemRequest> requests =
        items.stream()
            .map(item -> new InventoryItemRequest(item.productId(), item.quantity()))
            .toList();
    CheckInventoryCommand command = new CheckInventoryCommand(orderId, requests);
    saveToOutbox(
        orderId,
        CheckInventoryCommand.class.getName(),
        "inventory-check-commands-topic",
        command);
  }

  @Override
  @Transactional
  public void sendProcessPaymentCommand(String orderId, String customerId, BigDecimal totalAmount) {
    ProcessPaymentCommand command = new ProcessPaymentCommand(orderId, customerId, totalAmount);
    saveToOutbox(
        orderId, ProcessPaymentCommand.class.getName(), "payment-commands-topic", command);
  }

  @Override
  @Transactional
  public void sendDeductInventoryCommand(String orderId, List<InventoryItemInfo> items) {
    List<InventoryItemRequest> requests =
        items.stream()
            .map(item -> new InventoryItemRequest(item.productId(), item.quantity()))
            .toList();
    DeductInventoryCommand command = new DeductInventoryCommand(orderId, requests);
    saveToOutbox(
        orderId,
        DeductInventoryCommand.class.getName(),
        "inventory-deduct-commands-topic",
        command);
  }

  @Override
  @Transactional
  public void sendRefundInventoryCommand(String orderId, List<InventoryItemInfo> items) {
    List<InventoryItemRequest> requests =
        items.stream()
            .map(item -> new InventoryItemRequest(item.productId(), item.quantity()))
            .toList();
    RefundInventoryCommand command = new RefundInventoryCommand(orderId, requests);
    saveToOutbox(
        orderId,
        RefundInventoryCommand.class.getName(),
        "inventory-refund-commands-topic",
        command);
  }

  @Override
  @Transactional
  public void sendSendEmailNotificationCommand(String orderId, String customerId) {
    SendEmailNotificationCommand command = new SendEmailNotificationCommand(orderId, customerId);
    saveToOutbox(
        orderId,
        SendEmailNotificationCommand.class.getName(),
        "notification-commands-topic",
        command);
  }

  private void saveToOutbox(String orderId, String eventType, String topic, Object command) {
    try {
      OutboxMessageJpaEntity outbox =
          OutboxMessageJpaEntity.builder()
              .id(UUID.randomUUID().toString())
              .aggregateType("ORDER")
              .aggregateId(orderId)
              .eventType(eventType)
              .topic(topic)
              .payload(objectMapper.writeValueAsString(command))
              .status(OutboxStatus.PENDING)
              .createdAt(LocalDateTime.now())
              .build();
      outboxRepository.save(outbox);
    } catch (Exception e) {
      throw new RuntimeException("Failed to serialize outbox message for topic: " + topic, e);
    }
  }
}
