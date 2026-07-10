package com.ecommerce.common.reply;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentReplyEvent {
  private String orderId;
  private String status; // "SUCCESS" or "FAILED"
  private String message;
}
