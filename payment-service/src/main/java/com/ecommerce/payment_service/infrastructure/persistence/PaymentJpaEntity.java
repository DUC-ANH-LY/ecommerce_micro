package com.ecommerce.payment_service.infrastructure.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "payment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentJpaEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "order_id", nullable = false)
  private String orderId;

  @Column(name = "customer_id", nullable = false)
  private String customerId;

  @Column(name = "amount", nullable = false)
  private BigDecimal amount;

  @Column(name = "status", nullable = false)
  private String status;

  @Column(name = "created_at")
  private LocalDateTime createdAt;
}
