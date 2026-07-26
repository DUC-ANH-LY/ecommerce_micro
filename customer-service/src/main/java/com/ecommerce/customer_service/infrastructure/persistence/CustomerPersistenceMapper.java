package com.ecommerce.customer_service.infrastructure.persistence;

import com.ecommerce.customer_service.domain.model.Customer;

public class CustomerPersistenceMapper {

  public static Customer toDomain(CustomerJpaEntity entity) {
    if (entity == null) {
      return null;
    }
    return Customer.builder()
        .id(entity.getId())
        .username(entity.getUsername())
        .email(entity.getEmail())
        .firstName(entity.getFirstName())
        .lastName(entity.getLastName())
        .phoneNumber(entity.getPhoneNumber())
        .address(entity.getAddress())
        .createdAt(entity.getCreatedAt())
        .updatedAt(entity.getUpdatedAt())
        .build();
  }

  public static CustomerJpaEntity toJpaEntity(Customer domain) {
    if (domain == null) {
      return null;
    }
    return CustomerJpaEntity.builder()
        .id(domain.getId())
        .username(domain.getUsername())
        .email(domain.getEmail())
        .firstName(domain.getFirstName())
        .lastName(domain.getLastName())
        .phoneNumber(domain.getPhoneNumber())
        .address(domain.getAddress())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .build();
  }
}
