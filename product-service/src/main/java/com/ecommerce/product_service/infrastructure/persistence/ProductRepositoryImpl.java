package com.ecommerce.product_service.infrastructure.persistence;

import com.ecommerce.product_service.application.port.interfaces.ProductRepository;
import com.ecommerce.product_service.domain.model.Category;
import com.ecommerce.product_service.domain.model.Product;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductRepositoryImpl implements ProductRepository {

  private final ProductMongoRepository productMongoRepository;

  @Override
  @Cacheable(value = "products", key = "#pageable.pageNumber + '-' + #pageable.pageSize")
  public Page<Product> findAll(Pageable pageable) {
    log.info(
        "Fetching products from DB for page {} with size {}",
        pageable.getPageNumber(),
        pageable.getPageSize());
    return productMongoRepository.findAll(pageable).map(ProductPersistenceMapper::toDomain);
  }

  @Override
  public List<Product> findByIdInOrCategoriesIn(
      List<String> productIds, List<Category> matchedCategories) {
    List<CategoryMongoEntity> mongoCategories =
        matchedCategories.stream()
            .map(CategoryPersistenceMapper::toMongoEntity)
            .collect(Collectors.toList());
    return productMongoRepository.findByIdInOrCategoriesIn(productIds, mongoCategories).stream()
        .map(ProductPersistenceMapper::toDomain)
        .collect(Collectors.toList());
  }

  @Override
  public Product save(Product product) {
    ProductMongoEntity entity = ProductPersistenceMapper.toMongoEntity(product);
    ProductMongoEntity saved = productMongoRepository.save(entity);
    return ProductPersistenceMapper.toDomain(saved);
  }

  @Override
  public Optional<Product> findById(String id) {
    return productMongoRepository.findById(id).map(ProductPersistenceMapper::toDomain);
  }

  @Override
  public void deleteById(String id) {
    productMongoRepository.deleteById(id);
  }
}
