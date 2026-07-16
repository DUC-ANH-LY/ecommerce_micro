package com.ecommerce.inventory_service.kafka;

import com.ecommerce.common.command.CheckInventoryCommand;
import com.ecommerce.common.command.DeductInventoryCommand;
import com.ecommerce.common.reply.InventoryReplyEvent;
import com.ecommerce.inventory_service.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaInventoryCommandConsumer {

  private final InventoryService inventoryService;
  private final KafkaTemplate<String, Object> kafkaTemplate;

  @KafkaListener(topics = "inventory-check-commands-topic", groupId = "inventory-service-group")
  public void consumeCheckInventoryCommand(CheckInventoryCommand command) {
    handleCheckInventory(command);
  }

  @KafkaListener(topics = "inventory-deduct-commands-topic", groupId = "inventory-service-group")
  public void consumeDeductInventoryCommand(DeductInventoryCommand command) {
    handleDeductInventory(command);
  }

  private void handleCheckInventory(CheckInventoryCommand command) {
    log.info("Received CheckInventoryCommand for order: {}", command.getOrderId());
    try {
      inventoryService.check(command.getItems());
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
      inventoryService.deduct(command.getItems());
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
}
