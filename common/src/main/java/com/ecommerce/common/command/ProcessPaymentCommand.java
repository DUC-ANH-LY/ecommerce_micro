package com.ecommerce.common.command;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessPaymentCommand {
  @Builder.Default
  private String messageId = UUID.randomUUID().toString();
  @Builder.Default
  private LocalDateTime timestamp = LocalDateTime.now();
  private String orderId;
  private String customerId;
  private BigDecimal amount;

  public ProcessPaymentCommand(String orderId, String customerId, BigDecimal amount) {
    this.messageId = UUID.randomUUID().toString();
    this.timestamp = LocalDateTime.now();
    this.orderId = orderId;
    this.customerId = customerId;
    this.amount = amount;
  }
}
