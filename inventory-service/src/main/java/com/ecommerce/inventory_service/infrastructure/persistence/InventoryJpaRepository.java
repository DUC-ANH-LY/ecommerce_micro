package com.ecommerce.inventory_service.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryJpaRepository extends JpaRepository<InventoryJpaEntity, Long> {

  Optional<InventoryJpaEntity> findByProductId(String productId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT i FROM InventoryJpaEntity i WHERE i.productId = :productId")
  Optional<InventoryJpaEntity> findByProductIdWithLock(@Param("productId") String productId);

  List<InventoryJpaEntity> findByProductIdIn(List<String> productIds);
}
