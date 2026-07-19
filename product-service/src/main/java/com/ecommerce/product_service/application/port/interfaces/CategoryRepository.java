package com.ecommerce.product_service.application.port.interfaces;

import com.ecommerce.product_service.domain.model.Category;
import java.util.List;
import java.util.Optional;

public interface CategoryRepository {
  List<Category> findAllById(Iterable<String> ids);

  Category save(Category category);

  Optional<Category> findById(String id);

  List<Category> findAll();

  void delete(Category category);
}
