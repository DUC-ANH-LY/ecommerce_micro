package com.ecommerce.order_service.infrastructure.persistence;

import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.domain.model.OrderItem;
import com.ecommerce.order_service.service.SequenceGeneratorService;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class OrderPersistenceMapper {

  private final SequenceGeneratorService sequenceGenerator;

  public OrderPersistenceMapper(SequenceGeneratorService sequenceGenerator) {
    this.sequenceGenerator = sequenceGenerator;
  }

  public OrderJpaEntity toJpaEntity(Order order) {
    if (order == null) {
      return null;
    }

    OrderJpaEntity jpaEntity =
        OrderJpaEntity.builder()
            .id(order.getId())
            .customerId(order.getCustomerId())
            .totalAmount(order.getTotalAmount())
            .status(order.getStatus())
            .createdAt(order.getCreatedAt())
            .updatedAt(order.getUpdatedAt())
            .build();

    List<OrderItemJpaEntity> itemEntities =
        order.getItems().stream()
            .map(item -> toItemJpaEntity(item, jpaEntity))
            .collect(Collectors.toList());

    jpaEntity.setItems(itemEntities);
    return jpaEntity;
  }

  private OrderItemJpaEntity toItemJpaEntity(OrderItem item, OrderJpaEntity orderJpaEntity) {
    if (item == null) {
      return null;
    }

    String itemId = item.getId();
    if (itemId == null || itemId.trim().isEmpty()) {
      long seq = sequenceGenerator.generateSequence("OrderItem_sequence");
      itemId = String.format("ordit%016d", seq);
    }

    return OrderItemJpaEntity.builder()
        .id(itemId)
        .order(orderJpaEntity)
        .productId(item.getProductId())
        .productName(item.getProductName())
        .quantity(item.getQuantity())
        .price(item.getPrice())
        .build();
  }

  public Order toDomain(OrderJpaEntity jpaEntity) {
    if (jpaEntity == null) {
      return null;
    }

    List<OrderItem> items =
        jpaEntity.getItems().stream().map(this::toItemDomain).collect(Collectors.toList());

    return new Order(
        jpaEntity.getId(),
        jpaEntity.getCustomerId(),
        items,
        jpaEntity.getTotalAmount(),
        jpaEntity.getStatus(),
        jpaEntity.getCreatedAt(),
        jpaEntity.getUpdatedAt());
  }

  private OrderItem toItemDomain(OrderItemJpaEntity itemJpaEntity) {
    if (itemJpaEntity == null) {
      return null;
    }

    return new OrderItem(
        itemJpaEntity.getId(),
        itemJpaEntity.getProductId(),
        itemJpaEntity.getProductName(),
        itemJpaEntity.getQuantity(),
        itemJpaEntity.getPrice());
  }
}
