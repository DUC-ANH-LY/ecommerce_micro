package com.ecommerce.product_service.service.impl;

import com.ecommerce.product_service.dto.request.ProductRequest;
import com.ecommerce.product_service.dto.response.ApiResponse;
import com.ecommerce.product_service.dto.response.InventoryResponse;
import com.ecommerce.product_service.entity.Category;
import com.ecommerce.product_service.entity.Product;
import com.ecommerce.product_service.exception.AppException;
import com.ecommerce.product_service.exception.ErrorCode;
import com.ecommerce.product_service.repository.CategoryRepository;
import com.ecommerce.product_service.repository.ProductRepository;
import com.ecommerce.product_service.repository.ProductSearchRepository;
import com.ecommerce.product_service.service.ProductService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.data.elasticsearch.core.query.StringQuery;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

  private final ProductRepository productRepository;
  private final CategoryRepository categoryRepository;

  private final ProductSearchRepository productSearchRepository;
  private final ElasticsearchOperations elasticsearchOperations;

  private final RestClient inventoryServiceRestClient;

  @org.springframework.beans.factory.annotation.Autowired
  @org.springframework.context.annotation.Lazy
  private ProductServiceImpl self;

  public Page<Product> getProducts(int page, int size) {
    Page<Product> products = self.getProductsFromDb(page, size);
    populateStockForProducts(products.getContent());
    return products;
  }

  @Cacheable(value = "products", key = "#page + '-' + #size")
  public Page<Product> getProductsFromDb(int page, int size) {
    log.info("Fetching products from DB for page {} with size {}", page, size);
    return productRepository.findAll(PageRequest.of(page, size));
  }

  public Page<Product> searchProducts(String keyword, int page, int size) {
    log.info("Searching products with keyword '{}' for page {} with size {}", keyword, page, size);
    String queryString =
        "{\"query_string\": {\"query\": \"*"
            + keyword
            + "* OR "
            + keyword
            + "~\", \"fields\": [\"name\", \"description\", \"categories\"], \"lenient\": true}}";
    Query query = new StringQuery(queryString);
    query.setPageable(PageRequest.of(page, size));

    SearchHits<Object> searchHits =
        elasticsearchOperations.search(
            query, Object.class, IndexCoordinates.of("products", "categories"));

    List<String> productIds = new ArrayList<>();
    List<String> categoryIds = new ArrayList<>();
    java.util.Map<String, Float> scoreMap = new java.util.HashMap<>();

    for (SearchHit<Object> hit : searchHits) {
      scoreMap.put(hit.getId(), hit.getScore());
      if ("products".equals(hit.getIndex())) {
        productIds.add(hit.getId());
      } else if ("categories".equals(hit.getIndex())) {
        categoryIds.add(hit.getId());
      }
    }

    if (productIds.isEmpty() && categoryIds.isEmpty()) {
      return Page.empty(PageRequest.of(page, size));
    }

    List<Category> matchedCategories = Collections.emptyList();
    if (!categoryIds.isEmpty()) {
      matchedCategories = categoryRepository.findAllById(categoryIds);
    }

    List<Product> products =
        productRepository.findByIdInOrCategoriesIn(productIds, matchedCategories);

    // Sort products by Elasticsearch relevance score (Descending)
    products.sort(
        (p1, p2) -> {
          float score1 = scoreMap.getOrDefault(p1.getId(), 0f);
          if (p1.getCategories() != null) {
            for (Category c : p1.getCategories()) {
              score1 = Math.max(score1, scoreMap.getOrDefault(c.getId(), 0f));
            }
          }
          float score2 = scoreMap.getOrDefault(p2.getId(), 0f);
          if (p2.getCategories() != null) {
            for (Category c : p2.getCategories()) {
              score2 = Math.max(score2, scoreMap.getOrDefault(c.getId(), 0f));
            }
          }
          return Float.compare(score2, score1);
        });

    // Simple manual pagination for the resulting products (since they are fetched combined)
    int start = (int) PageRequest.of(page, size).getOffset();
    int end = Math.min((start + size), products.size());
    List<Product> pagedProducts =
        products.isEmpty() || start >= products.size()
            ? Collections.emptyList()
            : products.subList(start, end);

    populateStockForProducts(pagedProducts);

    return new org.springframework.data.domain.PageImpl<>(
        pagedProducts, PageRequest.of(page, size), products.size());
  }

  @Override
  public void syncToElasticsearch() {
    System.out.println(
        "syncToElasticsearch is now handled by Debezium CDC and Elasticsearch Sink Connector.");
  }

  @Override
  @CacheEvict(
      value = {"products", "productSearch"},
      allEntries = true)
  public Product createProduct(ProductRequest request) {
    log.info("Creating new product with name: {}", request.getName());
    Set<Category> categories = new HashSet<>();
    if (request.getCategoryIds() != null && !request.getCategoryIds().isEmpty()) {
      categories = new HashSet<>(categoryRepository.findAllById(request.getCategoryIds()));
    }

    Product product =
        Product.builder()
            .name(request.getName())
            .description(request.getDescription())
            .price(request.getPrice())
            .stock(request.getStock())
            .categories(categories)
            .build();

    product = productRepository.save(product);
    updateInventoryStock(product.getId(), request.getStock());
    return product;
  }

  @Override
  public Product getProductById(String id) {
    log.info("Fetching product by id: {}", id);
    Product product =
        productRepository
            .findById(id)
            .orElseThrow(
                () -> {
                  log.error("Product not found with id: {}", id);
                  return new com.ecommerce.product_service.exception.AppException(
                      com.ecommerce.product_service.exception.ErrorCode.PRODUCT_NOT_FOUND);
                });
    product.setStock(getInventoryStock(id));
    return product;
  }

  @Override
  @CacheEvict(
      value = {"products", "productSearch"},
      allEntries = true)
  public Product updateProduct(String id, ProductRequest request) {
    log.info("Updating product with id: {}", id);
    Product existing = getProductById(id);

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
    updateInventoryStock(existing.getId(), request.getStock());
    return existing;
  }

  @Override
  @CacheEvict(
      value = {"products", "productSearch"},
      allEntries = true)
  public void deleteProduct(String id) {
    log.info("Deleting product with id: {}", id);
    productRepository.deleteById(id);
  }

  private void updateInventoryStock(String productId, Integer quantity) {
    try {
      inventoryServiceRestClient
          .put()
          .uri(
              uriBuilder ->
                  uriBuilder
                      .path("/api/inventory/{productId}")
                      .queryParam("quantity", quantity)
                      .build(productId))
          .retrieve()
          .toBodilessEntity();
      log.info("Successfully updated stock for product {} to {}", productId, quantity);
    } catch (Exception e) {
      log.error(
          "Error updating stock for product {} to {} in inventory-service", productId, quantity, e);
      throw new AppException(ErrorCode.INVENTORY_SERVICE_ERROR);
    }
  }

  private Integer getInventoryStock(String productId) {
    try {
      ApiResponse<InventoryResponse> response =
          inventoryServiceRestClient
              .get()
              .uri("/api/inventory/{productId}", productId)
              .retrieve()
              .body(
                  new org.springframework.core.ParameterizedTypeReference<
                      ApiResponse<InventoryResponse>>() {});
      if (response != null && response.getData() != null) {
        return response.getData().getQuantity();
      }
      return 0;
    } catch (Exception e) {
      log.error("Error fetching stock for product {} from inventory-service", productId, e);
      return 0;
    }
  }

  private void populateStockForProducts(List<Product> products) {
    if (products == null || products.isEmpty()) {
      return;
    }
    List<String> productIds = products.stream().map(Product::getId).toList();
    try {
      ApiResponse<List<InventoryResponse>> response =
          inventoryServiceRestClient
              .get()
              .uri(
                  uriBuilder ->
                      uriBuilder
                          .path("/api/inventory/bulk")
                          .queryParam("productIds", productIds)
                          .build())
              .retrieve()
              .body(
                  new org.springframework.core.ParameterizedTypeReference<
                      ApiResponse<List<InventoryResponse>>>() {});
      if (response != null && response.getData() != null) {
        java.util.Map<String, Integer> stockMap =
            response.getData().stream()
                .collect(
                    java.util.stream.Collectors.toMap(
                        InventoryResponse::getProductId,
                        InventoryResponse::getQuantity,
                        (q1, q2) -> q1));
        for (Product product : products) {
          product.setStock(stockMap.getOrDefault(product.getId(), 0));
        }
      } else {
        for (Product product : products) {
          product.setStock(0);
        }
      }
    } catch (Exception e) {
      log.error("Error fetching bulk stock from inventory-service for products: {}", productIds, e);
      for (Product product : products) {
        product.setStock(0);
      }
    }
  }
}
