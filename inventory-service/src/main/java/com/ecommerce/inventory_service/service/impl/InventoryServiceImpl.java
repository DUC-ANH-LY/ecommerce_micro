package com.ecommerce.inventory_service.service.impl;

import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.inventory_service.dto.response.InventoryResponse;
import com.ecommerce.inventory_service.entity.Inventory;
import com.ecommerce.inventory_service.exception.AppException;
import com.ecommerce.inventory_service.exception.ErrorCode;
import com.ecommerce.inventory_service.repository.InventoryRepository;
import com.ecommerce.inventory_service.service.InventoryService;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryServiceImpl implements InventoryService {

  private final InventoryRepository inventoryRepository;

  @Override
  @Transactional(rollbackFor = Exception.class)
  public void checkAndDeduct(List<InventoryItemRequest> items) {
    log.info("Checking and deducting inventory for {} items", items.size());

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
                    return new AppException(ErrorCode.INVENTORY_NOT_FOUND);
                  });

      if (inventory.getQuantity() < item.getQuantity()) {
        log.error(
            "Insufficient stock for product {}. Available: {}, Requested: {}",
            item.getProductId(),
            inventory.getQuantity(),
            item.getQuantity());
        throw new AppException(ErrorCode.INSUFFICIENT_STOCK);
      }

      int newQuantity = inventory.getQuantity() - item.getQuantity();
      inventory.setQuantity(newQuantity);
      inventoryRepository.save(inventory);
      log.info(
          "Deducted {} units of product {}. New stock: {}",
          item.getQuantity(),
          item.getProductId(),
          newQuantity);
    }
  }

  @Override
  @Transactional(readOnly = true)
  public void check(List<InventoryItemRequest> items) {
    log.info("Checking inventory availability for {} items", items.size());
    for (InventoryItemRequest item : items) {
      Inventory inventory =
          inventoryRepository
              .findByProductId(item.getProductId())
              .orElseThrow(
                  () -> {
                    log.error("Inventory record not found for product: {}", item.getProductId());
                    return new AppException(ErrorCode.INVENTORY_NOT_FOUND);
                  });

      if (inventory.getQuantity() < item.getQuantity()) {
        log.error(
            "Insufficient stock for product {}. Available: {}, Requested: {}",
            item.getProductId(),
            inventory.getQuantity(),
            item.getQuantity());
        throw new AppException(ErrorCode.INSUFFICIENT_STOCK);
      }
    }
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public void deduct(List<InventoryItemRequest> items) {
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
                    return new AppException(ErrorCode.INVENTORY_NOT_FOUND);
                  });

      if (inventory.getQuantity() < item.getQuantity()) {
        log.error(
            "Insufficient stock during deduction for product {}. Available: {}, Requested: {}",
            item.getProductId(),
            inventory.getQuantity(),
            item.getQuantity());
        throw new AppException(ErrorCode.INSUFFICIENT_STOCK);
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
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public void refund(List<InventoryItemRequest> items) {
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
  }

  @Override
  @Transactional
  public void updateStock(String productId, Integer quantity) {
    log.info("Updating stock for product {} to {}", productId, quantity);
    Inventory inventory =
        inventoryRepository
            .findByProductId(productId)
            .orElseGet(() -> Inventory.builder().productId(productId).quantity(0).build());

    inventory.setQuantity(quantity);
    inventoryRepository.save(inventory);
  }

  @Override
  @Transactional(readOnly = true)
  public InventoryResponse getStock(String productId) {
    log.info("Fetching stock for product {}", productId);
    return inventoryRepository
        .findByProductId(productId)
        .map(i -> new InventoryResponse(i.getProductId(), i.getQuantity()))
        .orElse(new InventoryResponse(productId, 0));
  }

  @Override
  @Transactional(readOnly = true)
  public List<InventoryResponse> getStocks(List<String> productIds) {
    log.info("Fetching bulk stock for {} products", productIds.size());
    List<Inventory> inventories = inventoryRepository.findByProductIdIn(productIds);
    Map<String, Integer> stockMap =
        inventories.stream()
            .collect(Collectors.toMap(Inventory::getProductId, Inventory::getQuantity));

    return productIds.stream()
        .map(id -> new InventoryResponse(id, stockMap.getOrDefault(id, 0)))
        .toList();
  }
}
