package com.ecommerce.order_service.service.impl;

import com.ecommerce.order_service.exception.AppException;
import com.ecommerce.order_service.exception.ErrorCode;
import com.ecommerce.order_service.service.PaymentService;
import java.math.BigDecimal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class PaymentServiceImpl implements PaymentService {

  @Override
  public void processPayment(String orderId, String customerId, BigDecimal amount) {
    log.info(
        "Processing payment of {} for order ID {} and customer ID {}", amount, orderId, customerId);

    // Simulate network delay
    try {
      Thread.sleep(500);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }

    if ("fail_payment".equals(customerId)) {
      log.error("Payment failed for customer: {}", customerId);
      throw new AppException(ErrorCode.PAYMENT_FAILED);
    }

    log.info("Payment successful of {} for order ID {}", amount, orderId);
  }

  @Override
  public void refundPayment(String orderId, String customerId, BigDecimal amount) {
    log.info(
        "Refunding payment of {} for order ID {} and customer ID {}", amount, orderId, customerId);

    // Simulate refund delay
    try {
      Thread.sleep(300);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }

    log.info("Payment refunded successfully of {} for order ID {}", amount, orderId);
  }
}
