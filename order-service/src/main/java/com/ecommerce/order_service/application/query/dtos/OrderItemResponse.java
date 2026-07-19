package com.ecommerce.order_service.application.query.dtos;

import java.math.BigDecimal;

public record OrderItemResponse(
    String id, String productId, String productName, Integer quantity, BigDecimal price) {}
