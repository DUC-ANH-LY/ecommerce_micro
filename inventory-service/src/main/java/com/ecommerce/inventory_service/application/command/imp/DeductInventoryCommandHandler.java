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
    log.info("DeductInventoryCommand is a no-op because stock was already reserved in the check step for {} items", command.items().size());
    return null;
  }
}
