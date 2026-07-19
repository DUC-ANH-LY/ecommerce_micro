package com.ecommerce.product_service.application.command.dtos;

public record UpdateProductCommand(String id, ProductRequest request) {}
