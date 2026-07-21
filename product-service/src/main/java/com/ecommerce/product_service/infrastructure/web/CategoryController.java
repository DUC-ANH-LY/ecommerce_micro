package com.ecommerce.product_service.infrastructure.web;

import com.ecommerce.product_service.application.command.dtos.CategoryRequest;
import com.ecommerce.product_service.application.command.dtos.CreateCategoryCommand;
import com.ecommerce.product_service.application.command.dtos.DeleteCategoryCommand;
import com.ecommerce.product_service.application.command.dtos.UpdateCategoryCommand;
import com.ecommerce.product_service.application.command.interfaces.CommandHandler;
import com.ecommerce.product_service.application.query.dtos.GetAllCategoriesQuery;
import com.ecommerce.product_service.application.query.dtos.GetCategoryByIdQuery;
import com.ecommerce.product_service.application.query.interfaces.QueryHandler;
import com.ecommerce.product_service.domain.model.Category;
import com.ecommerce.product_service.infrastructure.web.dto.response.ApiResponse;
import com.ecommerce.product_service.infrastructure.web.dto.response.CategoryResponse;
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

  private final CommandHandler<CreateCategoryCommand, Category> createCategoryCommandHandler;
  private final CommandHandler<UpdateCategoryCommand, Category> updateCategoryCommandHandler;
  private final CommandHandler<DeleteCategoryCommand, Void> deleteCategoryCommandHandler;
  private final QueryHandler<GetCategoryByIdQuery, Category> getCategoryByIdQueryHandler;
  private final QueryHandler<GetAllCategoriesQuery, List<Category>> getAllCategoriesQueryHandler;

  @PostMapping
  @Operation(summary = "Create a new category", description = "Adds a new category to the database")
  public ApiResponse<CategoryResponse> createCategory(
      @Valid @RequestBody CategoryRequest categoryRequest) {
    Category category =
        createCategoryCommandHandler.handle(new CreateCategoryCommand(categoryRequest));
    return ApiResponse.success(CategoryResponse.fromEntity(category));
  }

  @GetMapping("/{id}")
  @Operation(
      summary = "Get a category by ID",
      description = "Retrieves a category based on its unique ID")
  public ApiResponse<CategoryResponse> getCategoryById(@PathVariable String id) {
    Category category = getCategoryByIdQueryHandler.handle(new GetCategoryByIdQuery(id));
    return ApiResponse.success(CategoryResponse.fromEntity(category));
  }

  @GetMapping
  @Operation(
      summary = "Get all categories",
      description = "Retrieves a list of all categories in the database")
  public ApiResponse<List<CategoryResponse>> getAllCategories() {
    List<CategoryResponse> categories =
        getAllCategoriesQueryHandler.handle(new GetAllCategoriesQuery()).stream()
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
    Category category =
        updateCategoryCommandHandler.handle(new UpdateCategoryCommand(id, categoryRequest));
    return ApiResponse.success(CategoryResponse.fromEntity(category));
  }

  @DeleteMapping("/{id}")
  @Operation(
      summary = "Delete a category",
      description = "Removes a category from the database by its ID")
  public ApiResponse<Void> deleteCategory(@PathVariable String id) {
    deleteCategoryCommandHandler.handle(new DeleteCategoryCommand(id));
    return ApiResponse.success(null, "Category deleted successfully");
  }

  @PostMapping("/sync")
  @Operation(
      summary = "Sync categories to Elasticsearch",
      description = "Synchronizes all categories from MongoDB to Elasticsearch")
  public ApiResponse<String> syncCategories() {
    System.out.println(
        "syncToElasticsearch is now handled by Debezium CDC and Elasticsearch Sink Connector.");
    return ApiResponse.success("Category sync to Elasticsearch initiated/completed successfully.");
  }
}
