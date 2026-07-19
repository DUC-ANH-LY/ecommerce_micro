package com.ecommerce.product_service.application.query.imp;

import com.ecommerce.product_service.application.port.interfaces.InventoryClientPort;
import com.ecommerce.product_service.application.port.interfaces.ProductRepository;
import com.ecommerce.product_service.application.query.dtos.GetProductByIdQuery;
import com.ecommerce.product_service.application.query.interfaces.QueryHandler;
import com.ecommerce.product_service.domain.model.Product;
import com.ecommerce.product_service.exception.AppException;
import com.ecommerce.product_service.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Slf4j
public class GetProductByIdQueryHandler implements QueryHandler<GetProductByIdQuery, Product> {

  private final ProductRepository productRepository;
  private final InventoryClientPort inventoryClientPort;

  @Override
  public Product handle(GetProductByIdQuery query) {
    String id = query.id();
    log.info("Handling GetProductByIdQuery for product: {}", id);

    Product product =
        productRepository
            .findById(id)
            .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));

    try {
      product.setStock(inventoryClientPort.getInventoryStock(id));
    } catch (Exception e) {
      log.error("Error fetching stock for product {} from inventory-service", id, e);
      product.setStock(0);
    }
    return product;
  }
}
