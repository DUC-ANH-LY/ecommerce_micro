package com.ecommerce.product_service.controller;

import com.ecommerce.product_service.dto.request.ProductRequest;
import com.ecommerce.product_service.dto.response.ApiResponse;
import com.ecommerce.product_service.dto.response.ProductResponse;
import com.ecommerce.product_service.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@Slf4j
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Product", description = "Endpoints for managing products")
public class ProductController {

  private final ProductService productService;

  @GetMapping
  @Operation(
      summary = "Get all products",
      description = "Retrieves a paginated list of all products in the database")
  public ApiResponse<Page<ProductResponse>> getProducts(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    Page<ProductResponse> products =
        productService.getProducts(page, size).map(ProductResponse::fromEntity);
    return ApiResponse.success(products);
  }

  @GetMapping("/search")
  @Operation(
      summary = "Search products",
      description =
          "Searches for products by keyword in their name or description using Elasticsearch")
  public ApiResponse<Page<ProductResponse>> searchProducts(
      @RequestParam String keyword,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    Page<ProductResponse> products =
        productService.searchProducts(keyword, page, size).map(ProductResponse::fromEntity);
    return ApiResponse.success(products);
  }

  @PostMapping("/sync")
  @Operation(
      summary = "Sync products to Elasticsearch",
      description =
          "Initiates a background task to synchronize all products from MongoDB to Elasticsearch")
  public ApiResponse<String> syncData() {
    // Run in background so request doesn't timeout
    new Thread(productService::syncToElasticsearch).start();
    return ApiResponse.success("Sync started in the background!");
  }

  @PostMapping
  @Operation(summary = "Create a new product", description = "Adds a new product to the database")
  public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
    return ApiResponse.success(ProductResponse.fromEntity(productService.createProduct(request)));
  }

  @GetMapping("/{id}")
  @Operation(
      summary = "Get product by ID",
      description = "Retrieves details of a specific product by its ID")
  public ApiResponse<ProductResponse> getProductById(@PathVariable String id) {
    log.info("Received request to fetch product details for ID: {}", id);
    return ApiResponse.success(ProductResponse.fromEntity(productService.getProductById(id)));
  }

  @PutMapping("/{id}")
  @Operation(
      summary = "Update a product",
      description = "Updates details of an existing product by its ID")
  public ApiResponse<ProductResponse> updateProduct(
      @PathVariable String id, @Valid @RequestBody ProductRequest request) {
    return ApiResponse.success(
        ProductResponse.fromEntity(productService.updateProduct(id, request)));
  }

  @DeleteMapping("/{id}")
  @Operation(
      summary = "Delete a product",
      description = "Removes a product from the database by its ID")
  public ApiResponse<Void> deleteProduct(@PathVariable String id) {
    productService.deleteProduct(id);
    return ApiResponse.success(null, "Product deleted successfully");
  }
}
