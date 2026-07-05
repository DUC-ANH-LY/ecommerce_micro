package com.ecommerce.inventory_service.kafka;

import com.ecommerce.common.event.InventoryProcessedEvent;
import com.ecommerce.common.event.OrderCreatedEvent;
import com.ecommerce.inventory_service.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaOrderConsumer {

  private final InventoryService inventoryService;
  private final KafkaTemplate<String, Object> kafkaTemplate;

  @KafkaListener(topics = "order-created-topic", groupId = "inventory-service-group")
  public void consumeOrderCreatedEvent(OrderCreatedEvent event) {
    log.info("Received OrderCreatedEvent for order: {}", event.getOrderId());
    try {
      inventoryService.checkAndDeduct(event.getItems());
      log.info("Stock successfully deducted for order: {}", event.getOrderId());

      InventoryProcessedEvent response =
          new InventoryProcessedEvent(
              event.getOrderId(), "SUCCESS", "Stock deducted successfully", null);
      kafkaTemplate.send("inventory-processed-topic", response);
    } catch (Exception e) {
      log.error("Failed to deduct stock for order: {}", event.getOrderId(), e);
      InventoryProcessedEvent response =
          new InventoryProcessedEvent(event.getOrderId(), "FAILED", e.getMessage(), null);
      kafkaTemplate.send("inventory-processed-topic", response);
    }
  }
}
