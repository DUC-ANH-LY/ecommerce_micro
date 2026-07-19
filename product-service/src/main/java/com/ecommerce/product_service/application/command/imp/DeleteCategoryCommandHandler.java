package com.ecommerce.product_service.application.command.imp;

import com.ecommerce.product_service.application.command.dtos.DeleteCategoryCommand;
import com.ecommerce.product_service.application.command.interfaces.CommandHandler;
import com.ecommerce.product_service.application.port.interfaces.CategoryRepository;
import com.ecommerce.product_service.domain.model.Category;
import com.ecommerce.product_service.exception.AppException;
import com.ecommerce.product_service.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Slf4j
public class DeleteCategoryCommandHandler implements CommandHandler<DeleteCategoryCommand, Void> {

  private final CategoryRepository categoryRepository;

  @Override
  public Void handle(DeleteCategoryCommand command) {
    String id = command.id();
    log.info("Deleting category with id: {}", id);

    Category existing =
        categoryRepository
            .findById(id)
            .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));

    categoryRepository.delete(existing);
    return null;
  }
}
