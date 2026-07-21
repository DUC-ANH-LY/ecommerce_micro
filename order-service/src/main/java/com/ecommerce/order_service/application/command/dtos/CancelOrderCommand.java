package com.ecommerce.order_service.application.command.dtos;

public record CancelOrderCommand(String orderId, String reason) {}
