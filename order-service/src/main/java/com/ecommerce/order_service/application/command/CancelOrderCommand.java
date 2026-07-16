package com.ecommerce.order_service.application.command;

public record CancelOrderCommand(String orderId, String reason) {}
