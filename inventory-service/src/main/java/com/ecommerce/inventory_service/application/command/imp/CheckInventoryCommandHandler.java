package com.ecommerce.inventory_service.application.command.imp;

import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.inventory_service.application.command.dtos.CheckInventoryCommand;
import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import com.ecommerce.inventory_service.application.exception.imp.InventoryApplicationException;
import com.ecommerce.inventory_service.application.port.interfaces.InventoryRepository;
import com.ecommerce.inventory_service.domain.model.Inventory;
import com.ecommerce.inventory_service.exception.ErrorCode;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

@Slf4j
public class CheckInventoryCommandHandler implements CommandHandler<CheckInventoryCommand, Void> {

  private final InventoryRepository inventoryRepository;
  private final RedissonClient redissonClient;

  public CheckInventoryCommandHandler(
      InventoryRepository inventoryRepository, RedissonClient redissonClient) {
    this.inventoryRepository = inventoryRepository;
    this.redissonClient = redissonClient;
  }

  @Override
  public Void handle(CheckInventoryCommand command) {
    List<InventoryItemRequest> items = command.items();
    if (items == null || items.isEmpty()) {
      return null;
    }

    log.info("Checking and reserving stock availability for {} items", items.size());

    // Sort items by product ID to prevent deadlocks under concurrent requests
    List<InventoryItemRequest> sortedItems =
        items.stream().sorted(Comparator.comparing(InventoryItemRequest::getProductId)).toList();

    List<String> productIds = sortedItems.stream().map(InventoryItemRequest::getProductId).toList();
    List<RLock> locks =
        productIds.stream().map(id -> redissonClient.getLock("lock:product:" + id)).toList();
    RLock lock =
        locks.size() == 1 ? locks.get(0) : redissonClient.getMultiLock(locks.toArray(new RLock[0]));

    boolean acquired = false;
    try {
      // Wait up to 2 seconds for lock, auto-release after 5 seconds
      acquired = lock.tryLock(2000, 5000, TimeUnit.MILLISECONDS);
      if (!acquired) {
        log.error("Failed to acquire Redis lock for products: {}", productIds);
        throw new InventoryApplicationException(ErrorCode.UNCATEGORIZED_EXCEPTION);
      }

      log.info("Acquired Redis lock for products: {}", productIds);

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
              "Insufficient stock for product {}. Available: {}, Requested: {}",
              item.getProductId(),
              inventory.getQuantity(),
              item.getQuantity());
          throw new InventoryApplicationException(ErrorCode.INSUFFICIENT_STOCK);
        }

        int newQuantity = inventory.getQuantity() - item.getQuantity();
        inventory.setQuantity(newQuantity);
        inventoryRepository.save(inventory);
        log.info(
            "Successfully reserved {} units of product {}. New stock: {}",
            item.getQuantity(),
            item.getProductId(),
            newQuantity);
      }

    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new RuntimeException("Lock acquisition interrupted", e);
    } finally {
      if (acquired && lock.isHeldByCurrentThread()) {
        try {
          lock.unlock();
          log.info("Released Redis lock for products: {}", productIds);
        } catch (Exception e) {
          log.error("Error releasing Redis lock for products: {}", productIds, e);
        }
      }
    }

    return null;
  }
}
