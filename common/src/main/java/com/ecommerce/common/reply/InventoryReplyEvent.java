package com.ecommerce.common.reply;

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
public class InventoryReplyEvent {
  @Builder.Default
  private String messageId = UUID.randomUUID().toString();
  @Builder.Default
  private LocalDateTime timestamp = LocalDateTime.now();
  private String orderId;
  private String status; // "SUCCESS" or "FAILED"
  private String message;
  private String step; // "CHECK" or "DEDUCT"

  public InventoryReplyEvent(String orderId, String status, String message, String step) {
    this.messageId = UUID.randomUUID().toString();
    this.timestamp = LocalDateTime.now();
    this.orderId = orderId;
    this.status = status;
    this.message = message;
    this.step = step;
  }
}
