package com.ecommerce.product_service.application.command.imp;

import com.ecommerce.product_service.application.command.dtos.CategoryRequest;
import com.ecommerce.product_service.application.command.dtos.UpdateCategoryCommand;
import com.ecommerce.product_service.application.command.interfaces.CommandHandler;
import com.ecommerce.product_service.application.port.interfaces.CategoryRepository;
import com.ecommerce.product_service.domain.model.Category;
import com.ecommerce.product_service.exception.AppException;
import com.ecommerce.product_service.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Slf4j
public class UpdateCategoryCommandHandler
    implements CommandHandler<UpdateCategoryCommand, Category> {

  private final CategoryRepository categoryRepository;

  @Override
  public Category handle(UpdateCategoryCommand command) {
    String id = command.id();
    CategoryRequest request = command.request();
    log.info("Updating category with id: {}", id);

    Category existing =
        categoryRepository
            .findById(id)
            .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));

    existing.setName(request.getName());
    existing.setDescription(request.getDescription());
    return categoryRepository.save(existing);
  }
}
