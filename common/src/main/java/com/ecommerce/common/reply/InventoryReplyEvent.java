package com.ecommerce.common.reply;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryReplyEvent {
  private String orderId;
  private String status; // "SUCCESS" or "FAILED"
  private String message;
  private String step; // "CHECK" or "DEDUCT"
}
