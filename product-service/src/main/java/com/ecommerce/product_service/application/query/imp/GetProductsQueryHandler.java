package com.ecommerce.product_service.application.query.imp;

import com.ecommerce.product_service.application.port.interfaces.InventoryClientPort;
import com.ecommerce.product_service.application.port.interfaces.ProductRepository;
import com.ecommerce.product_service.application.query.dtos.GetProductsQuery;
import com.ecommerce.product_service.application.query.interfaces.QueryHandler;
import com.ecommerce.product_service.domain.model.Product;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@RequiredArgsConstructor
@Slf4j
public class GetProductsQueryHandler implements QueryHandler<GetProductsQuery, Page<Product>> {

  private final ProductRepository productRepository;
  private final InventoryClientPort inventoryClientPort;

  @Override
  public Page<Product> handle(GetProductsQuery query) {
    log.info("Handling GetProductsQuery for page {} with size {}", query.page(), query.size());
    Page<Product> productsPage =
        productRepository.findAll(PageRequest.of(query.page(), query.size()));
    populateStockForProducts(productsPage.getContent());
    return productsPage;
  }

  private void populateStockForProducts(List<Product> products) {
    if (products == null || products.isEmpty()) {
      return;
    }
    List<String> productIds = products.stream().map(Product::getId).toList();
    try {
      Map<String, Integer> stockMap = inventoryClientPort.getBulkInventoryStock(productIds);
      for (Product product : products) {
        product.setStock(stockMap.getOrDefault(product.getId(), 0));
      }
    } catch (Exception e) {
      log.error("Error fetching bulk stock from inventory-service for products: {}", productIds, e);
      for (Product product : products) {
        product.setStock(0);
      }
    }
  }
}
