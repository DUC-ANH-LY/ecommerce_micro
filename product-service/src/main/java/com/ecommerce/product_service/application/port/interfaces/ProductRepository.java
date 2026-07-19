package com.ecommerce.product_service.application.port.interfaces;

import com.ecommerce.product_service.domain.model.Category;
import com.ecommerce.product_service.domain.model.Product;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductRepository {
  Page<Product> findAll(Pageable pageable);

  List<Product> findByIdInOrCategoriesIn(List<String> productIds, List<Category> matchedCategories);

  Product save(Product product);

  Optional<Product> findById(String id);

  void deleteById(String id);
}
