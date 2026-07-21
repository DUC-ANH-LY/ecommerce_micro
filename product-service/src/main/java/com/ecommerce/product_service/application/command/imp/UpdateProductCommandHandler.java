package com.ecommerce.product_service.application.command.imp;

import com.ecommerce.product_service.application.command.dtos.ProductRequest;
import com.ecommerce.product_service.application.command.dtos.UpdateProductCommand;
import com.ecommerce.product_service.application.command.interfaces.CommandHandler;
import com.ecommerce.product_service.application.port.interfaces.CategoryRepository;
import com.ecommerce.product_service.application.port.interfaces.InventoryClientPort;
import com.ecommerce.product_service.application.port.interfaces.ProductRepository;
import com.ecommerce.product_service.domain.model.Category;
import com.ecommerce.product_service.domain.model.Product;
import com.ecommerce.product_service.exception.AppException;
import com.ecommerce.product_service.exception.ErrorCode;
import java.util.HashSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;

@RequiredArgsConstructor
@Slf4j
public class UpdateProductCommandHandler implements CommandHandler<UpdateProductCommand, Product> {

  private final ProductRepository productRepository;
  private final CategoryRepository categoryRepository;
  private final InventoryClientPort inventoryClientPort;

  @Override
  @CacheEvict(
      value = {"products", "productSearch"},
      allEntries = true)
  public Product handle(UpdateProductCommand command) {
    String id = command.id();
    ProductRequest request = command.request();
    log.info("Updating product with id: {}", id);

    Product existing =
        productRepository
            .findById(id)
            .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));

    Set<Category> categories = existing.getCategories();
    if (request.getCategoryIds() != null) {
      categories = new HashSet<>(categoryRepository.findAllById(request.getCategoryIds()));
    }

    existing.setName(request.getName());
    existing.setDescription(request.getDescription());
    existing.setPrice(request.getPrice());
    existing.setStock(request.getStock());
    existing.setCategories(categories);

    existing = productRepository.save(existing);
    inventoryClientPort.updateInventoryStock(existing.getId(), request.getStock());
    return existing;
  }
}
