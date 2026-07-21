package com.ecommerce.order_service.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DatabaseSequenceRepository extends JpaRepository<DatabaseSequence, String> {}
