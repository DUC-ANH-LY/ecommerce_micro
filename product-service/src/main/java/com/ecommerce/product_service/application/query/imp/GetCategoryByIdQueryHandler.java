package com.ecommerce.product_service.application.query.imp;

import com.ecommerce.product_service.application.port.interfaces.CategoryRepository;
import com.ecommerce.product_service.application.query.dtos.GetCategoryByIdQuery;
import com.ecommerce.product_service.application.query.interfaces.QueryHandler;
import com.ecommerce.product_service.domain.model.Category;
import com.ecommerce.product_service.exception.AppException;
import com.ecommerce.product_service.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Slf4j
public class GetCategoryByIdQueryHandler implements QueryHandler<GetCategoryByIdQuery, Category> {

  private final CategoryRepository categoryRepository;

  @Override
  public Category handle(GetCategoryByIdQuery query) {
    String id = query.id();
    log.info("Handling GetCategoryByIdQuery for category: {}", id);
    return categoryRepository
        .findById(id)
        .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
  }
}
