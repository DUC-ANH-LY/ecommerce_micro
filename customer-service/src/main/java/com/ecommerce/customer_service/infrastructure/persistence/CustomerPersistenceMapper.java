package com.ecommerce.customer_service.infrastructure.persistence;

import com.ecommerce.customer_service.domain.model.Customer;

public class CustomerPersistenceMapper {

  public static Customer toDomain(CustomerJpaEntity entity) {
    if (entity == null) {
      return null;
    }
    return Customer.builder()
        .id(entity.getId())
        .name(entity.getName())
        .email(entity.getEmail())
        .build();
  }

  public static CustomerJpaEntity toJpaEntity(Customer domain) {
    if (domain == null) {
      return null;
    }
    return CustomerJpaEntity.builder()
        .id(domain.getId())
        .name(domain.getName())
        .email(domain.getEmail())
        .build();
  }
}
