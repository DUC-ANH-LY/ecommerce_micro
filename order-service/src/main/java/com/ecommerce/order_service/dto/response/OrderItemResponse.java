package com.ecommerce.order_service.dto.response;

import com.ecommerce.order_service.entity.OrderItem;
import java.math.BigDecimal;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemResponse {
  private String id;
  private String productId;
  private String productName;
  private Integer quantity;
  private BigDecimal price;

  public static OrderItemResponse fromEntity(OrderItem item) {
    return OrderItemResponse.builder()
        .id(item.getId())
        .productId(item.getProductId())
        .productName(item.getProductName())
        .quantity(item.getQuantity())
        .price(item.getPrice())
        .build();
  }
}
