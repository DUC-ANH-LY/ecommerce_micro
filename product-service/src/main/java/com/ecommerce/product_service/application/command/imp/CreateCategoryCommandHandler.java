package com.ecommerce.product_service.application.command.imp;

import com.ecommerce.product_service.application.command.dtos.CategoryRequest;
import com.ecommerce.product_service.application.command.dtos.CreateCategoryCommand;
import com.ecommerce.product_service.application.command.interfaces.CommandHandler;
import com.ecommerce.product_service.application.port.interfaces.CategoryRepository;
import com.ecommerce.product_service.domain.model.Category;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Slf4j
public class CreateCategoryCommandHandler
    implements CommandHandler<CreateCategoryCommand, Category> {

  private final CategoryRepository categoryRepository;

  @Override
  public Category handle(CreateCategoryCommand command) {
    CategoryRequest request = command.request();
    log.info("Creating category: {}", request.getName());
    Category category =
        Category.builder().name(request.getName()).description(request.getDescription()).build();
    return categoryRepository.save(category);
  }
}
