package com.ecommerce.product_service.infrastructure.persistence;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductMongoRepository extends MongoRepository<ProductMongoEntity, String> {
  List<ProductMongoEntity> findByIdInOrCategoriesIn(
      List<String> productIds, List<CategoryMongoEntity> categories);
}
