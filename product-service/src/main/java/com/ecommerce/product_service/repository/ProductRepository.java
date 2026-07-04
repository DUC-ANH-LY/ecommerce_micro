package com.ecommerce.product_service.repository;

import com.ecommerce.product_service.entity.Category;
import com.ecommerce.product_service.entity.Product;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends MongoRepository<Product, String> {
  Page<Product> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
      String name, String description, Pageable pageable);

  Page<Product> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCaseOrCategoriesIn(
      String name, String description, Collection<Category> categories, Pageable pageable);

  List<Product> findByIdInOrCategoriesIn(Collection<String> ids, Collection<Category> categories);
}
