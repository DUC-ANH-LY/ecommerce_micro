package com.ecommerce.product_service.infrastructure.web;

import com.ecommerce.product_service.application.command.dtos.CreateProductCommand;
import com.ecommerce.product_service.application.command.dtos.DeleteProductCommand;
import com.ecommerce.product_service.application.command.dtos.ProductRequest;
import com.ecommerce.product_service.application.command.dtos.UpdateProductCommand;
import com.ecommerce.product_service.application.command.interfaces.CommandHandler;
import com.ecommerce.product_service.application.query.dtos.GetProductByIdQuery;
import com.ecommerce.product_service.application.query.dtos.GetProductsQuery;
import com.ecommerce.product_service.application.query.dtos.SearchProductsQuery;
import com.ecommerce.product_service.application.query.interfaces.QueryHandler;
import com.ecommerce.product_service.domain.model.Product;
import com.ecommerce.product_service.infrastructure.web.dto.response.ApiResponse;
import com.ecommerce.product_service.infrastructure.web.dto.response.ProductResponse;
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

  private final CommandHandler<CreateProductCommand, Product> createProductCommandHandler;
  private final CommandHandler<UpdateProductCommand, Product> updateProductCommandHandler;
  private final CommandHandler<DeleteProductCommand, Void> deleteProductCommandHandler;
  private final QueryHandler<GetProductsQuery, Page<Product>> getProductsQueryHandler;
  private final QueryHandler<SearchProductsQuery, Page<Product>> searchProductsQueryHandler;
  private final QueryHandler<GetProductByIdQuery, Product> getProductByIdQueryHandler;

  @GetMapping
  @Operation(
      summary = "Get all products",
      description = "Retrieves a paginated list of all products in the database")
  public ApiResponse<Page<ProductResponse>> getProducts(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    Page<ProductResponse> products =
        getProductsQueryHandler
            .handle(new GetProductsQuery(page, size))
            .map(ProductResponse::fromEntity);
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
        searchProductsQueryHandler
            .handle(new SearchProductsQuery(keyword, page, size))
            .map(ProductResponse::fromEntity);
    return ApiResponse.success(products);
  }

  @PostMapping("/sync")
  @Operation(
      summary = "Sync products to Elasticsearch",
      description =
          "Initiates a background task to synchronize all products from MongoDB to Elasticsearch")
  public ApiResponse<String> syncData() {
    new Thread(
            () ->
                System.out.println(
                    "syncToElasticsearch is now handled by Debezium CDC and Elasticsearch Sink Connector."))
        .start();
    return ApiResponse.success("Sync started in the background!");
  }

  @PostMapping
  @Operation(summary = "Create a new product", description = "Adds a new product to the database")
  public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
    Product product = createProductCommandHandler.handle(new CreateProductCommand(request));
    return ApiResponse.success(ProductResponse.fromEntity(product));
  }

  @GetMapping("/{id}")
  @Operation(
      summary = "Get product by ID",
      description = "Retrieves details of a specific product by its ID")
  public ApiResponse<ProductResponse> getProductById(@PathVariable String id) {
    log.info("Received request to fetch product details for ID: {}", id);
    Product product = getProductByIdQueryHandler.handle(new GetProductByIdQuery(id));
    return ApiResponse.success(ProductResponse.fromEntity(product));
  }

  @PutMapping("/{id}")
  @Operation(
      summary = "Update a product",
      description = "Updates details of an existing product by its ID")
  public ApiResponse<ProductResponse> updateProduct(
      @PathVariable String id, @Valid @RequestBody ProductRequest request) {
    Product product = updateProductCommandHandler.handle(new UpdateProductCommand(id, request));
    return ApiResponse.success(ProductResponse.fromEntity(product));
  }

  @DeleteMapping("/{id}")
  @Operation(
      summary = "Delete a product",
      description = "Removes a product from the database by its ID")
  public ApiResponse<Void> deleteProduct(@PathVariable String id) {
    deleteProductCommandHandler.handle(new DeleteProductCommand(id));
    return ApiResponse.success(null, "Product deleted successfully");
  }
}
