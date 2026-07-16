package com.ecommerce.order_service.domain.model;

import java.math.BigDecimal;

public class OrderItem {
  private final String id;
  private final String productId;
  private final String productName;
  private final Integer quantity;
  private final BigDecimal price;

  public OrderItem(
      String id, String productId, String productName, Integer quantity, BigDecimal price) {
    if (productId == null || productId.trim().isEmpty()) {
      throw new IllegalArgumentException("Product ID cannot be null or empty");
    }
    if (productName == null || productName.trim().isEmpty()) {
      throw new IllegalArgumentException("Product name cannot be null or empty");
    }
    if (quantity == null || quantity <= 0) {
      throw new IllegalArgumentException("Quantity must be greater than zero");
    }
    if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("Price cannot be negative");
    }
    this.id = id;
    this.productId = productId;
    this.productName = productName;
    this.quantity = quantity;
    this.price = price;
  }

  public String getId() {
    return id;
  }

  public String getProductId() {
    return productId;
  }

  public String getProductName() {
    return productName;
  }

  public Integer getQuantity() {
    return quantity;
  }

  public BigDecimal getPrice() {
    return price;
  }
}
