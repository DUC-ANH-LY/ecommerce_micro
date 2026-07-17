package com.ecommerce.order_service.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Request body for creating an order")
public class OrderRequest {
  @NotBlank(message = "Customer ID is required")
  @Schema(description = "The ID of the customer placing the order", example = "customer_12345")
  private String customerId;

  @NotEmpty(message = "Order must contain at least one item")
  @Valid
  @Schema(description = "List of items in the order")
  private List<OrderItemRequest> items;
}
