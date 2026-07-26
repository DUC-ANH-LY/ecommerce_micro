package com.ecommerce.inventory_service.infrastructure.persistence;

import com.ecommerce.common.outbox.OutboxStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboxRepository extends JpaRepository<OutboxMessageJpaEntity, String> {
  long countByStatus(OutboxStatus status);

  @Query(
      value =
          "SELECT * FROM outbox_messages WHERE status = 'PENDING' AND retry_count < 5 ORDER BY"
              + " created_at ASC LIMIT 50 FOR UPDATE SKIP LOCKED",
      nativeQuery = true)
  List<OutboxMessageJpaEntity> findPendingMessagesForUpdate();
}
