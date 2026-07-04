package com.ecommerce.product_service.repository;

import com.ecommerce.product_service.entity.Category;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends MongoRepository<Category, String> {
  List<Category> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
      String name, String description);
}
