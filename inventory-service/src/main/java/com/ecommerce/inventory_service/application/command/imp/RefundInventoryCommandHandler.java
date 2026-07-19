package com.ecommerce.inventory_service.application.command.imp;

import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.inventory_service.application.command.dtos.RefundInventoryCommand;
import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import com.ecommerce.inventory_service.application.port.interfaces.InventoryRepository;
import com.ecommerce.inventory_service.domain.model.Inventory;
import java.util.Comparator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class RefundInventoryCommandHandler implements CommandHandler<RefundInventoryCommand, Void> {

  private final InventoryRepository inventoryRepository;

  public RefundInventoryCommandHandler(InventoryRepository inventoryRepository) {
    this.inventoryRepository = inventoryRepository;
  }

  @Override
  public Void handle(RefundInventoryCommand command) {
    List<InventoryItemRequest> items = command.items();
    log.info("Refunding inventory for {} items", items.size());

    // Sort items by product ID to prevent database deadlocks
    List<InventoryItemRequest> sortedItems =
        items.stream().sorted(Comparator.comparing(InventoryItemRequest::getProductId)).toList();

    for (InventoryItemRequest item : sortedItems) {
      Inventory inventory =
          inventoryRepository
              .findByProductIdWithLock(item.getProductId())
              .orElseGet(
                  () -> {
                    log.warn(
                        "Inventory record not found for refund of product: {}. Creating a new one.",
                        item.getProductId());
                    return Inventory.builder().productId(item.getProductId()).quantity(0).build();
                  });

      int newQuantity = inventory.getQuantity() + item.getQuantity();
      inventory.setQuantity(newQuantity);
      inventoryRepository.save(inventory);
      log.info(
          "Refunded {} units of product {}. New stock: {}",
          item.getQuantity(),
          item.getProductId(),
          newQuantity);
    }
    return null;
  }
}
