package com.ecommerce.payment_service.service.impl;

import com.ecommerce.payment_service.entity.Payment;
import com.ecommerce.payment_service.exception.AppException;
import com.ecommerce.payment_service.exception.ErrorCode;
import com.ecommerce.payment_service.repository.PaymentRepository;
import com.ecommerce.payment_service.service.PaymentService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {
  private final PaymentRepository paymentRepository;

  @Override
  public void processPayment(String orderId, String customerId, BigDecimal amount) {
    log.info(
        "Processing payment of {} for order ID {} and customer ID {}", amount, orderId, customerId);

    try {
      Thread.sleep(500);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }

    if ("fail_payment".equals(customerId)) {
      log.error("Payment failed for customer: {}", customerId);
      Payment payment =
          Payment.builder()
              .orderId(orderId)
              .customerId(customerId)
              .amount(amount)
              .status("FAILED")
              .createdAt(LocalDateTime.now())
              .build();
      paymentRepository.save(payment);
      throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
    }

    Payment payment =
        Payment.builder()
            .orderId(orderId)
            .customerId(customerId)
            .amount(amount)
            .status("SUCCESS")
            .createdAt(LocalDateTime.now())
            .build();
    paymentRepository.save(payment);

    log.info("Payment successful of {} for order ID {}", amount, orderId);
  }
}
