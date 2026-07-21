package com.ecommerce.product_service.application.query.dtos;

public record SearchProductsQuery(String keyword, int page, int size) {}
