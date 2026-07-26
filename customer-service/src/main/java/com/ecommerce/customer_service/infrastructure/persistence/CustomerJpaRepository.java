package com.ecommerce.customer_service.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerJpaRepository extends JpaRepository<CustomerJpaEntity, String> {
  Optional<CustomerJpaEntity> findByUsername(String username);

  Optional<CustomerJpaEntity> findByEmail(String email);
}
