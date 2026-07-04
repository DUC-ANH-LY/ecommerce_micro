package com.ecommerce.order_service.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItem implements Serializable {
  private String productId;
  private String productName;
  private Integer quantity;
  private BigDecimal price;
}
