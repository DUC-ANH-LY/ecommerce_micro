package com.ecommerce.payment_service.infrastructure.persistence;

import com.ecommerce.payment_service.domain.model.Payment;

public class PaymentPersistenceMapper {

  public static Payment toDomain(PaymentJpaEntity entity) {
    if (entity == null) {
      return null;
    }
    return Payment.builder()
        .id(entity.getId())
        .orderId(entity.getOrderId())
        .customerId(entity.getCustomerId())
        .amount(entity.getAmount())
        .status(entity.getStatus())
        .createdAt(entity.getCreatedAt())
        .build();
  }

  public static PaymentJpaEntity toJpaEntity(Payment domain) {
    if (domain == null) {
      return null;
    }
    return PaymentJpaEntity.builder()
        .id(domain.getId())
        .orderId(domain.getOrderId())
        .customerId(domain.getCustomerId())
        .amount(domain.getAmount())
        .status(domain.getStatus())
        .createdAt(domain.getCreatedAt())
        .build();
  }
}
