package com.ecommerce.common.event;

import com.ecommerce.common.dto.InventoryItemRequest;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProcessedEvent {
  private String orderId;
  private List<InventoryItemRequest> items;
  private String status; // SUCCESS or FAILED
  private String message;
}
