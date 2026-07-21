package com.ecommerce.order_service.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request body for an individual item in an order")
public class OrderItemRequest {
  @NotBlank(message = "Product ID is required")
  @Schema(description = "The ID of the product", example = "1")
  private String productId;

  @NotNull(message = "Quantity is required")
  @Min(value = 1, message = "Quantity must be at least 1")
  @Schema(description = "The quantity of the product ordered", example = "2")
  private Integer quantity;
}
