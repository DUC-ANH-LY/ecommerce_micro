package com.ecommerce.product_service.controller;

import com.ecommerce.product_service.dto.request.CategoryRequest;
import com.ecommerce.product_service.dto.response.ApiResponse;
import com.ecommerce.product_service.dto.response.CategoryResponse;
import com.ecommerce.product_service.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@Tag(name = "Category", description = "Endpoints for managing categories")
public class CategoryController {

  private final CategoryService categoryService;

  @PostMapping
  @Operation(summary = "Create a new category", description = "Adds a new category to the database")
  public ApiResponse<CategoryResponse> createCategory(
      @Valid @RequestBody CategoryRequest categoryRequest) {
    return ApiResponse.success(
        CategoryResponse.fromEntity(categoryService.createCategory(categoryRequest)));
  }

  @GetMapping("/{id}")
  @Operation(
      summary = "Get a category by ID",
      description = "Retrieves a category based on its unique ID")
  public ApiResponse<CategoryResponse> getCategoryById(@PathVariable String id) {
    return ApiResponse.success(CategoryResponse.fromEntity(categoryService.getCategoryById(id)));
  }

  @GetMapping
  @Operation(
      summary = "Get all categories",
      description = "Retrieves a list of all categories in the database")
  public ApiResponse<List<CategoryResponse>> getAllCategories() {
    List<CategoryResponse> categories =
        categoryService.getAllCategories().stream()
            .map(CategoryResponse::fromEntity)
            .collect(Collectors.toList());
    return ApiResponse.success(categories);
  }

  @PutMapping("/{id}")
  @Operation(
      summary = "Update a category",
      description = "Updates an existing category's name or description")
  public ApiResponse<CategoryResponse> updateCategory(
      @PathVariable String id, @Valid @RequestBody CategoryRequest categoryRequest) {
    return ApiResponse.success(
        CategoryResponse.fromEntity(categoryService.updateCategory(id, categoryRequest)));
  }

  @DeleteMapping("/{id}")
  @Operation(
      summary = "Delete a category",
      description = "Removes a category from the database by its ID")
  public ApiResponse<Void> deleteCategory(@PathVariable String id) {
    categoryService.deleteCategory(id);
    return ApiResponse.success(null, "Category deleted successfully");
  }

  @PostMapping("/sync")
  @Operation(
      summary = "Sync categories to Elasticsearch",
      description = "Synchronizes all categories from MongoDB to Elasticsearch")
  public ApiResponse<String> syncCategories() {
    categoryService.syncToElasticsearch();
    return ApiResponse.success("Category sync to Elasticsearch initiated/completed successfully.");
  }
}
