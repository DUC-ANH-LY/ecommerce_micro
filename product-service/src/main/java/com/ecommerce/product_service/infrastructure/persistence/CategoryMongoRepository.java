package com.ecommerce.product_service.infrastructure.persistence;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryMongoRepository extends MongoRepository<CategoryMongoEntity, String> {}
