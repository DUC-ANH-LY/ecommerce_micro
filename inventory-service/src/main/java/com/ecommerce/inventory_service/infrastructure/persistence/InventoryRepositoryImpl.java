package com.ecommerce.inventory_service.infrastructure.persistence;

import com.ecommerce.inventory_service.application.port.interfaces.InventoryRepository;
import com.ecommerce.inventory_service.application.query.dtos.InventoryResponse;
import com.ecommerce.inventory_service.application.query.interfaces.InventoryQueryPort;
import com.ecommerce.inventory_service.domain.model.Inventory;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryRepositoryImpl implements InventoryRepository, InventoryQueryPort {

  private final InventoryJpaRepository inventoryJpaRepository;

  @Override
  public Inventory save(Inventory inventory) {
    InventoryJpaEntity jpaEntity = InventoryPersistenceMapper.toJpaEntity(inventory);
    InventoryJpaEntity saved = inventoryJpaRepository.save(jpaEntity);
    return InventoryPersistenceMapper.toDomain(saved);
  }

  @Override
  public Optional<Inventory> findByProductId(String productId) {
    return inventoryJpaRepository
        .findByProductId(productId)
        .map(InventoryPersistenceMapper::toDomain);
  }

  @Override
  public Optional<Inventory> findByProductIdWithLock(String productId) {
    return inventoryJpaRepository
        .findByProductIdWithLock(productId)
        .map(InventoryPersistenceMapper::toDomain);
  }

  @Override
  public List<Inventory> findByProductIdIn(List<String> productIds) {
    return inventoryJpaRepository.findByProductIdIn(productIds).stream()
        .map(InventoryPersistenceMapper::toDomain)
        .toList();
  }

  @Override
  public InventoryResponse getStock(String productId) {
    log.info("Fetching stock for product {}", productId);
    return inventoryJpaRepository
        .findByProductId(productId)
        .map(i -> new InventoryResponse(i.getProductId(), i.getQuantity()))
        .orElse(new InventoryResponse(productId, 0));
  }

  @Override
  public List<InventoryResponse> getStocks(List<String> productIds) {
    log.info("Fetching bulk stock for {} products", productIds.size());
    List<InventoryJpaEntity> inventories = inventoryJpaRepository.findByProductIdIn(productIds);
    Map<String, Integer> stockMap =
        inventories.stream()
            .collect(
                Collectors.toMap(
                    InventoryJpaEntity::getProductId, InventoryJpaEntity::getQuantity));

    return productIds.stream()
        .map(id -> new InventoryResponse(id, stockMap.getOrDefault(id, 0)))
        .toList();
  }
}
