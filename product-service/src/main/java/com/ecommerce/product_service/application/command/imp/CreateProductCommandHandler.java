package com.ecommerce.product_service.application.command.imp;

import com.ecommerce.product_service.application.command.dtos.CreateProductCommand;
import com.ecommerce.product_service.application.command.dtos.ProductRequest;
import com.ecommerce.product_service.application.command.interfaces.CommandHandler;
import com.ecommerce.product_service.application.port.interfaces.CategoryRepository;
import com.ecommerce.product_service.application.port.interfaces.InventoryClientPort;
import com.ecommerce.product_service.application.port.interfaces.ProductRepository;
import com.ecommerce.product_service.domain.model.Category;
import com.ecommerce.product_service.domain.model.Product;
import java.util.HashSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;

@RequiredArgsConstructor
@Slf4j
public class CreateProductCommandHandler implements CommandHandler<CreateProductCommand, Product> {

  private final ProductRepository productRepository;
  private final CategoryRepository categoryRepository;
  private final InventoryClientPort inventoryClientPort;

  @Override
  @CacheEvict(
      value = {"products", "productSearch"},
      allEntries = true)
  public Product handle(CreateProductCommand command) {
    ProductRequest request = command.request();
    log.info("Creating new product with name: {}", request.getName());

    Set<Category> categories = new HashSet<>();
    if (request.getCategoryIds() != null && !request.getCategoryIds().isEmpty()) {
      categories = new HashSet<>(categoryRepository.findAllById(request.getCategoryIds()));
    }

    Product product =
        Product.builder()
            .name(request.getName())
            .description(request.getDescription())
            .price(request.getPrice())
            .stock(request.getStock())
            .categories(categories)
            .build();

    product = productRepository.save(product);
    inventoryClientPort.updateInventoryStock(product.getId(), request.getStock());
    return product;
  }
}
