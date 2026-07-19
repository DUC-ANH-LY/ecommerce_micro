package com.ecommerce.payment_service.application.command.dtos;

import java.math.BigDecimal;

public record ProcessPaymentCommand(String orderId, String customerId, BigDecimal amount) {}
