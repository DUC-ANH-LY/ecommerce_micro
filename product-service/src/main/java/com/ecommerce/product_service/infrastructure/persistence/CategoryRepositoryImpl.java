package com.ecommerce.product_service.infrastructure.persistence;

import com.ecommerce.product_service.application.port.interfaces.CategoryRepository;
import com.ecommerce.product_service.domain.model.Category;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CategoryRepositoryImpl implements CategoryRepository {

  private final CategoryMongoRepository categoryMongoRepository;

  @Override
  public List<Category> findAllById(Iterable<String> ids) {
    return categoryMongoRepository.findAllById(ids).stream()
        .map(CategoryPersistenceMapper::toDomain)
        .collect(Collectors.toList());
  }

  @Override
  public Category save(Category category) {
    CategoryMongoEntity entity = CategoryPersistenceMapper.toMongoEntity(category);
    CategoryMongoEntity saved = categoryMongoRepository.save(entity);
    return CategoryPersistenceMapper.toDomain(saved);
  }

  @Override
  public Optional<Category> findById(String id) {
    return categoryMongoRepository.findById(id).map(CategoryPersistenceMapper::toDomain);
  }

  @Override
  public List<Category> findAll() {
    return categoryMongoRepository.findAll().stream()
        .map(CategoryPersistenceMapper::toDomain)
        .collect(Collectors.toList());
  }

  @Override
  public void delete(Category category) {
    CategoryMongoEntity entity = CategoryPersistenceMapper.toMongoEntity(category);
    categoryMongoRepository.delete(entity);
  }
}
