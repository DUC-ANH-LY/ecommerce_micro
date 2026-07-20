package com.ecommerce.common.command;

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
public class RefundInventoryCommand {
  private String orderId;
  private List<InventoryItemRequest> items;
}
