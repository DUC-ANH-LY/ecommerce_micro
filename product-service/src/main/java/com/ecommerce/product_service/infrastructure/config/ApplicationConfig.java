package com.ecommerce.product_service.infrastructure.config;

import com.ecommerce.product_service.application.command.dtos.*;
import com.ecommerce.product_service.application.command.imp.*;
import com.ecommerce.product_service.application.command.interfaces.CommandHandler;
import com.ecommerce.product_service.application.port.interfaces.*;
import com.ecommerce.product_service.application.query.dtos.*;
import com.ecommerce.product_service.application.query.imp.*;
import com.ecommerce.product_service.application.query.interfaces.QueryHandler;
import com.ecommerce.product_service.domain.model.*;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Page;

@Configuration
public class ApplicationConfig {

  @Bean
  public CommandHandler<CreateProductCommand, Product> createProductCommandHandler(
      ProductRepository productRepository,
      CategoryRepository categoryRepository,
      InventoryClientPort inventoryClientPort) {
    return new CreateProductCommandHandler(
        productRepository, categoryRepository, inventoryClientPort);
  }

  @Bean
  public CommandHandler<UpdateProductCommand, Product> updateProductCommandHandler(
      ProductRepository productRepository,
      CategoryRepository categoryRepository,
      InventoryClientPort inventoryClientPort) {
    return new UpdateProductCommandHandler(
        productRepository, categoryRepository, inventoryClientPort);
  }

  @Bean
  public CommandHandler<DeleteProductCommand, Void> deleteProductCommandHandler(
      ProductRepository productRepository) {
    return new DeleteProductCommandHandler(productRepository);
  }

  @Bean
  public CommandHandler<CreateCategoryCommand, Category> createCategoryCommandHandler(
      CategoryRepository categoryRepository) {
    return new CreateCategoryCommandHandler(categoryRepository);
  }

  @Bean
  public CommandHandler<UpdateCategoryCommand, Category> updateCategoryCommandHandler(
      CategoryRepository categoryRepository) {
    return new UpdateCategoryCommandHandler(categoryRepository);
  }

  @Bean
  public CommandHandler<DeleteCategoryCommand, Void> deleteCategoryCommandHandler(
      CategoryRepository categoryRepository) {
    return new DeleteCategoryCommandHandler(categoryRepository);
  }

  @Bean
  public QueryHandler<GetProductsQuery, Page<Product>> getProductsQueryHandler(
      ProductRepository productRepository, InventoryClientPort inventoryClientPort) {
    return new GetProductsQueryHandler(productRepository, inventoryClientPort);
  }

  @Bean
  public QueryHandler<SearchProductsQuery, Page<Product>> searchProductsQueryHandler(
      ProductRepository productRepository,
      CategoryRepository categoryRepository,
      ProductSearchPort productSearchPort,
      InventoryClientPort inventoryClientPort) {
    return new SearchProductsQueryHandler(
        productRepository, categoryRepository, productSearchPort, inventoryClientPort);
  }

  @Bean
  public QueryHandler<GetProductByIdQuery, Product> getProductByIdQueryHandler(
      ProductRepository productRepository, InventoryClientPort inventoryClientPort) {
    return new GetProductByIdQueryHandler(productRepository, inventoryClientPort);
  }

  @Bean
  public QueryHandler<GetCategoryByIdQuery, Category> getCategoryByIdQueryHandler(
      CategoryRepository categoryRepository) {
    return new GetCategoryByIdQueryHandler(categoryRepository);
  }

  @Bean
  public QueryHandler<GetAllCategoriesQuery, List<Category>> getAllCategoriesQueryHandler(
      CategoryRepository categoryRepository) {
    return new GetAllCategoriesQueryHandler(categoryRepository);
  }
}
