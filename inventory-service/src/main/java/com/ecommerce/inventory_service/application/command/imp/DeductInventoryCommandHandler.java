package com.ecommerce.inventory_service.application.command.imp;

import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.inventory_service.application.command.dtos.DeductInventoryCommand;
import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import com.ecommerce.inventory_service.application.exception.imp.InventoryApplicationException;
import com.ecommerce.inventory_service.application.port.interfaces.InventoryRepository;
import com.ecommerce.inventory_service.domain.model.Inventory;
import com.ecommerce.inventory_service.exception.ErrorCode;
import java.util.Comparator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DeductInventoryCommandHandler implements CommandHandler<DeductInventoryCommand, Void> {

  private final InventoryRepository inventoryRepository;

  public DeductInventoryCommandHandler(InventoryRepository inventoryRepository) {
    this.inventoryRepository = inventoryRepository;
  }

  @Override
  public Void handle(DeductInventoryCommand command) {
    List<InventoryItemRequest> items = command.items();
    log.info("Deducting stock for {} items", items.size());

    // Sort items by product ID to prevent database deadlocks under concurrent requests
    List<InventoryItemRequest> sortedItems =
        items.stream().sorted(Comparator.comparing(InventoryItemRequest::getProductId)).toList();

    for (InventoryItemRequest item : sortedItems) {
      Inventory inventory =
          inventoryRepository
              .findByProductIdWithLock(item.getProductId())
              .orElseThrow(
                  () -> {
                    log.error("Inventory record not found for product: {}", item.getProductId());
                    return new InventoryApplicationException(ErrorCode.INVENTORY_NOT_FOUND);
                  });

      if (inventory.getQuantity() < item.getQuantity()) {
        log.error(
            "Insufficient stock during deduction for product {}. Available: {}, Requested: {}",
            item.getProductId(),
            inventory.getQuantity(),
            item.getQuantity());
        throw new InventoryApplicationException(ErrorCode.INSUFFICIENT_STOCK);
      }

      int newQuantity = inventory.getQuantity() - item.getQuantity();
      inventory.setQuantity(newQuantity);
      inventoryRepository.save(inventory);
      log.info(
          "Successfully deducted {} units of product {}. New stock: {}",
          item.getQuantity(),
          item.getProductId(),
          newQuantity);
    }
    return null;
  }
}
