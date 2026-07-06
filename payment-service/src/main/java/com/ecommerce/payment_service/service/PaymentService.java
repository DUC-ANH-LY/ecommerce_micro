package com.ecommerce.payment_service.service;

import java.math.BigDecimal;

public interface PaymentService {
  void processPayment(String orderId, String customerId, BigDecimal amount);
}
