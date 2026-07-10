package com.ecommerce.common.event;

import com.ecommerce.common.dto.InventoryItemRequest;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreatedEvent {
  private String orderId;
  private String customerId;
  private BigDecimal totalAmount;
  private List<InventoryItemRequest> items;
}
