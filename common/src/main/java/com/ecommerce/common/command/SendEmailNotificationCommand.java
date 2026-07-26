package com.ecommerce.common.command;

import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendEmailNotificationCommand {
  @Builder.Default
  private String messageId = UUID.randomUUID().toString();
  @Builder.Default
  private LocalDateTime timestamp = LocalDateTime.now();
  private String orderId;
  private String customerId;

  public SendEmailNotificationCommand(String orderId, String customerId) {
    this.messageId = UUID.randomUUID().toString();
    this.timestamp = LocalDateTime.now();
    this.orderId = orderId;
    this.customerId = customerId;
  }
}
