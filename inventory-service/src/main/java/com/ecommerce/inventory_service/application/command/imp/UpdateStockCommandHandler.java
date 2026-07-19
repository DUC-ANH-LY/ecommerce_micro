package com.ecommerce.inventory_service.application.command.imp;

import com.ecommerce.inventory_service.application.command.dtos.UpdateStockCommand;
import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import com.ecommerce.inventory_service.application.port.interfaces.InventoryRepository;
import com.ecommerce.inventory_service.domain.model.Inventory;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UpdateStockCommandHandler implements CommandHandler<UpdateStockCommand, Void> {

  private final InventoryRepository inventoryRepository;

  public UpdateStockCommandHandler(InventoryRepository inventoryRepository) {
    this.inventoryRepository = inventoryRepository;
  }

  @Override
  public Void handle(UpdateStockCommand command) {
    String productId = command.productId();
    Integer quantity = command.quantity();
    log.info("Updating stock for product {} to {}", productId, quantity);
    Inventory inventory =
        inventoryRepository
            .findByProductId(productId)
            .orElseGet(() -> Inventory.builder().productId(productId).quantity(0).build());

    inventory.setQuantity(quantity);
    inventoryRepository.save(inventory);
    return null;
  }
}
