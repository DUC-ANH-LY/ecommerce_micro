package com.ecommerce.inventory_service.infrastructure.persistence;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "inbox_messages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InboxMessageJpaEntity implements Serializable {
  @Id
  @Column(name = "id", length = 36, nullable = false)
  private String id;

  @Column(name = "handler_name", nullable = false)
  private String handlerName;

  @Column(name = "processed_at", nullable = false)
  private LocalDateTime processedAt;
}
