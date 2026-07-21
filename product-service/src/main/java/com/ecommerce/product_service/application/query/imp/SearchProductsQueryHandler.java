package com.ecommerce.product_service.application.query.imp;

import com.ecommerce.product_service.application.port.dtos.SearchResult;
import com.ecommerce.product_service.application.port.interfaces.CategoryRepository;
import com.ecommerce.product_service.application.port.interfaces.InventoryClientPort;
import com.ecommerce.product_service.application.port.interfaces.ProductRepository;
import com.ecommerce.product_service.application.port.interfaces.ProductSearchPort;
import com.ecommerce.product_service.application.query.dtos.SearchProductsQuery;
import com.ecommerce.product_service.application.query.interfaces.QueryHandler;
import com.ecommerce.product_service.domain.model.Category;
import com.ecommerce.product_service.domain.model.Product;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@RequiredArgsConstructor
@Slf4j
public class SearchProductsQueryHandler
    implements QueryHandler<SearchProductsQuery, Page<Product>> {

  private final ProductRepository productRepository;
  private final CategoryRepository categoryRepository;
  private final ProductSearchPort productSearchPort;
  private final InventoryClientPort inventoryClientPort;

  @Override
  public Page<Product> handle(SearchProductsQuery query) {
    log.info(
        "Handling SearchProductsQuery for keyword '{}' (page: {}, size: {})",
        query.keyword(),
        query.page(),
        query.size());

    SearchResult searchResult =
        productSearchPort.search(query.keyword(), query.page(), query.size());

    if (searchResult.productIds().isEmpty() && searchResult.categoryIds().isEmpty()) {
      return Page.empty(PageRequest.of(query.page(), query.size()));
    }

    List<Category> matchedCategories = Collections.emptyList();
    if (!searchResult.categoryIds().isEmpty()) {
      matchedCategories = categoryRepository.findAllById(searchResult.categoryIds());
    }

    List<Product> products =
        productRepository.findByIdInOrCategoriesIn(searchResult.productIds(), matchedCategories);

    // Sort products by Elasticsearch relevance score (Descending)
    products.sort(
        (p1, p2) -> {
          float score1 = searchResult.scoreMap().getOrDefault(p1.getId(), 0f);
          if (p1.getCategories() != null) {
            for (Category c : p1.getCategories()) {
              score1 = Math.max(score1, searchResult.scoreMap().getOrDefault(c.getId(), 0f));
            }
          }
          float score2 = searchResult.scoreMap().getOrDefault(p2.getId(), 0f);
          if (p2.getCategories() != null) {
            for (Category c : p2.getCategories()) {
              score2 = Math.max(score2, searchResult.scoreMap().getOrDefault(c.getId(), 0f));
            }
          }
          return Float.compare(score2, score1);
        });

    int start = (int) PageRequest.of(query.page(), query.size()).getOffset();
    int end = Math.min((start + query.size()), products.size());
    List<Product> pagedProducts =
        products.isEmpty() || start >= products.size()
            ? Collections.emptyList()
            : products.subList(start, end);

    populateStockForProducts(pagedProducts);

    return new PageImpl<>(
        pagedProducts, PageRequest.of(query.page(), query.size()), products.size());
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
