package com.ecommerce.customer_service.infrastructure.persistence;

import com.ecommerce.customer_service.application.port.interfaces.CustomerRepository;
import com.ecommerce.customer_service.application.query.interfaces.CustomerQueryPort;
import com.ecommerce.customer_service.domain.model.Customer;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CustomerRepositoryImpl implements CustomerRepository, CustomerQueryPort {

  private final CustomerJpaRepository customerJpaRepository;

  @Override
  public Customer save(Customer customer) {
    CustomerJpaEntity jpaEntity = CustomerPersistenceMapper.toJpaEntity(customer);
    CustomerJpaEntity saved = customerJpaRepository.save(jpaEntity);
    return CustomerPersistenceMapper.toDomain(saved);
  }

  @Override
  public Optional<Customer> findById(String id) {
    return customerJpaRepository.findById(id).map(CustomerPersistenceMapper::toDomain);
  }

  @Override
  public Optional<Customer> findByUsername(String username) {
    return customerJpaRepository.findByUsername(username).map(CustomerPersistenceMapper::toDomain);
  }

  @Override
  public Optional<Customer> findByEmail(String email) {
    return customerJpaRepository.findByEmail(email).map(CustomerPersistenceMapper::toDomain);
  }

  @Override
  public Optional<Customer> getCustomer(String id) {
    return findById(id);
  }
}
