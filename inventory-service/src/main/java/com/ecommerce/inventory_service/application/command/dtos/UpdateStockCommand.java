package com.ecommerce.inventory_service.application.command.dtos;

public record UpdateStockCommand(String productId, Integer quantity) {}
