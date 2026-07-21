package com.ecommerce.payment_service.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {
  private Long id;
  private String orderId;
  private String customerId;
  private BigDecimal amount;
  private String status;
  private LocalDateTime createdAt;
}
