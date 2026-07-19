package com.ecommerce.product_service.application.command.imp;

import com.ecommerce.product_service.application.command.dtos.DeleteProductCommand;
import com.ecommerce.product_service.application.command.interfaces.CommandHandler;
import com.ecommerce.product_service.application.port.interfaces.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;

@RequiredArgsConstructor
@Slf4j
public class DeleteProductCommandHandler implements CommandHandler<DeleteProductCommand, Void> {

  private final ProductRepository productRepository;

  @Override
  @CacheEvict(
      value = {"products", "productSearch"},
      allEntries = true)
  public Void handle(DeleteProductCommand command) {
    String id = command.id();
    log.info("Deleting product with id: {}", id);
    productRepository.deleteById(id);
    return null;
  }
}
