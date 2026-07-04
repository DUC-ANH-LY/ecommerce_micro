package com.ecommerce.order_service.repository;

import com.ecommerce.order_service.entity.DatabaseSequence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DatabaseSequenceRepository extends JpaRepository<DatabaseSequence, String> {}
