package com.ecommerce.order_service.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderRequest {
  @NotBlank(message = "Customer ID is required")
  private String customerId;

  @NotEmpty(message = "Order must contain at least one item")
  @Valid
  private List<OrderItemRequest> items;
}
