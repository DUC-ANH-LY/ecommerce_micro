package com.ecommerce.inventory_service.infrastructure.messaging;

import com.ecommerce.common.command.CheckInventoryCommand;
import com.ecommerce.common.command.DeductInventoryCommand;
import com.ecommerce.common.command.RefundInventoryCommand;
import com.ecommerce.common.reply.InventoryReplyEvent;
import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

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
  private final KafkaTemplate<String, Object> kafkaTemplate;

  @KafkaListener(topics = "inventory-check-commands-topic", groupId = "inventory-service-group")
  public void consumeCheckInventoryCommand(CheckInventoryCommand command) {
    handleCheckInventory(command);
  }

  @KafkaListener(topics = "inventory-deduct-commands-topic", groupId = "inventory-service-group")
  public void consumeDeductInventoryCommand(DeductInventoryCommand command) {
    handleDeductInventory(command);
  }

  @KafkaListener(topics = "inventory-refund-commands-topic", groupId = "inventory-service-group")
  public void consumeRefundInventoryCommand(RefundInventoryCommand command) {
    handleRefundInventory(command);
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
      kafkaTemplate.send("inventory-replies-topic", response);
    } catch (Exception e) {
      log.error("Failed to check stock for order: {}", command.getOrderId(), e);
      InventoryReplyEvent response =
          new InventoryReplyEvent(command.getOrderId(), "FAILED", e.getMessage(), "CHECK");
      kafkaTemplate.send("inventory-replies-topic", response);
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
      kafkaTemplate.send("inventory-replies-topic", response);
    } catch (Exception e) {
      log.error("Failed to deduct stock for order: {}", command.getOrderId(), e);
      InventoryReplyEvent response =
          new InventoryReplyEvent(command.getOrderId(), "FAILED", e.getMessage(), "DEDUCT");
      kafkaTemplate.send("inventory-replies-topic", response);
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
}
