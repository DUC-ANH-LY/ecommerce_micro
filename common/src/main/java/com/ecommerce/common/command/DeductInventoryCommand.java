package com.ecommerce.common.command;

import com.ecommerce.common.dto.InventoryItemRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeductInventoryCommand {
  @Builder.Default
  private String messageId = UUID.randomUUID().toString();
  @Builder.Default
  private LocalDateTime timestamp = LocalDateTime.now();
  private String orderId;
  private List<InventoryItemRequest> items;

  public DeductInventoryCommand(String orderId, List<InventoryItemRequest> items) {
    this.messageId = UUID.randomUUID().toString();
    this.timestamp = LocalDateTime.now();
    this.orderId = orderId;
    this.items = items;
  }
}
