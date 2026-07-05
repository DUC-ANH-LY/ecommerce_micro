package com.ecommerce.order_service.service;

import java.math.BigDecimal;

public interface PaymentService {
  void processPayment(String orderId, String customerId, BigDecimal amount);

  void refundPayment(String orderId, String customerId, BigDecimal amount);
}
