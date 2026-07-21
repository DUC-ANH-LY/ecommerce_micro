package com.ecommerce.order_service.application.port.dtos;

import java.math.BigDecimal;

public record ProductInfo(String id, String name, BigDecimal price) {}
