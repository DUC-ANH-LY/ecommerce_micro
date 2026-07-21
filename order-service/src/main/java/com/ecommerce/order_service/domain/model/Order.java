package com.ecommerce.order_service.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Order {
  private final String id;
  private final String customerId;
  private final List<OrderItem> items;
  private final BigDecimal totalAmount;
  private OrderStatus status;
  private final LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public Order(
      String id,
      String customerId,
      List<OrderItem> items,
      BigDecimal totalAmount,
      OrderStatus status,
      LocalDateTime createdAt,
      LocalDateTime updatedAt) {
    if (id == null || id.trim().isEmpty()) {
      throw new IllegalArgumentException("Order ID cannot be null or empty");
    }
    if (customerId == null || customerId.trim().isEmpty()) {
      throw new IllegalArgumentException("Customer ID cannot be null or empty");
    }
    if (items == null || items.isEmpty()) {
      throw new IllegalArgumentException("Order must contain at least one item");
    }
    if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("Total amount cannot be negative");
    }
    if (status == null) {
      throw new IllegalArgumentException("Order status cannot be null");
    }
    if (createdAt == null) {
      throw new IllegalArgumentException("CreatedAt timestamp cannot be null");
    }
    if (updatedAt == null) {
      throw new IllegalArgumentException("UpdatedAt timestamp cannot be null");
    }

    this.id = id;
    this.customerId = customerId;
    this.items = new ArrayList<>(items);
    this.totalAmount = totalAmount;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public void complete() {
    if (this.status != OrderStatus.PENDING) {
      throw new IllegalStateException("Only PENDING orders can be completed");
    }
    this.status = OrderStatus.COMPLETED;
    this.updatedAt = LocalDateTime.now();
  }

  public void cancel() {
    if (this.status != OrderStatus.PENDING) {
      throw new IllegalStateException("Only PENDING orders can be cancelled");
    }
    this.status = OrderStatus.CANCELLED;
    this.updatedAt = LocalDateTime.now();
  }

  public String getId() {
    return id;
  }

  public String getCustomerId() {
    return customerId;
  }

  public List<OrderItem> getItems() {
    return Collections.unmodifiableList(items);
  }

  public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public OrderStatus getStatus() {
    return status;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }
}
