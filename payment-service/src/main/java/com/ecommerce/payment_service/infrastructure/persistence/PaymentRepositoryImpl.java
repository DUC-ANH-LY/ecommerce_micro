package com.ecommerce.payment_service.infrastructure.persistence;

import com.ecommerce.payment_service.application.port.interfaces.PaymentRepository;
import com.ecommerce.payment_service.domain.model.Payment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentRepositoryImpl implements PaymentRepository {

  private final PaymentJpaRepository paymentJpaRepository;

  @Override
  public Payment save(Payment payment) {
    PaymentJpaEntity jpaEntity = PaymentPersistenceMapper.toJpaEntity(payment);
    PaymentJpaEntity saved = paymentJpaRepository.save(jpaEntity);
    return PaymentPersistenceMapper.toDomain(saved);
  }
}
