package com.ecommerce.payment_service.application.port.interfaces;

import com.ecommerce.payment_service.domain.model.Payment;

public interface PaymentRepository {
  Payment save(Payment payment);
}
