package com.ecommerce.product_service.application.query.imp;

import com.ecommerce.product_service.application.port.interfaces.CategoryRepository;
import com.ecommerce.product_service.application.query.dtos.GetAllCategoriesQuery;
import com.ecommerce.product_service.application.query.interfaces.QueryHandler;
import com.ecommerce.product_service.domain.model.Category;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Slf4j
public class GetAllCategoriesQueryHandler
    implements QueryHandler<GetAllCategoriesQuery, List<Category>> {

  private final CategoryRepository categoryRepository;

  @Override
  public List<Category> handle(GetAllCategoriesQuery query) {
    log.info("Handling GetAllCategoriesQuery");
    return categoryRepository.findAll();
  }
}
