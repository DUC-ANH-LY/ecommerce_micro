package com.ecommerce.notification_service.api.dtos;

public record SendEmailRequest(String orderId, String customerId) {}
