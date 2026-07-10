package com.ecommerce.common.event;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ecommerce.common.dto.InventoryItemRequest;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryProcessedEvent {
  private String orderId;
  private String status;
  private String message;
  private List<InventoryItemRequest> failedItems;
}
