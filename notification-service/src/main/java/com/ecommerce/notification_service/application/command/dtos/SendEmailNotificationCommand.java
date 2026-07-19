package com.ecommerce.notification_service.application.command.dtos;

public record SendEmailNotificationCommand(String orderId, String customerId) {}
