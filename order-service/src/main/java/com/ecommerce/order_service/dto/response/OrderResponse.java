package com.ecommerce.order_service.dto.response;

import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponse {
  private String id;
  private String customerId;
  private List<OrderItemResponse> items;
  private BigDecimal totalAmount;
  private OrderStatus status;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public static OrderResponse fromEntity(Order order) {
    return OrderResponse.builder()
        .id(order.getId())
        .customerId(order.getCustomerId())
        .items(
            order.getItems().stream()
                .map(OrderItemResponse::fromEntity)
                .collect(Collectors.toList()))
        .totalAmount(order.getTotalAmount())
        .status(order.getStatus())
        .createdAt(order.getCreatedAt())
        .updatedAt(order.getUpdatedAt())
        .build();
  }
}
