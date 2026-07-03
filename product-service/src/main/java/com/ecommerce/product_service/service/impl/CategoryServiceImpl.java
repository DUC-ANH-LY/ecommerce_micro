package com.ecommerce.product_service.service.impl;

import com.ecommerce.product_service.dto.request.CategoryRequest;
import com.ecommerce.product_service.entity.Category;
import com.ecommerce.product_service.repository.CategoryRepository;
import com.ecommerce.product_service.repository.CategorySearchRepository;
import com.ecommerce.product_service.document.CategoryDocument;
import com.ecommerce.product_service.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategorySearchRepository categorySearchRepository;

    @Override
    public Category createCategory(CategoryRequest categoryRequest) {
        Category category = Category.builder()
                .name(categoryRequest.getName())
                .description(categoryRequest.getDescription())
                .build();
        category = categoryRepository.save(category);
        return category;
    }

    @Override
    public Category getCategoryById(String id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new com.ecommerce.product_service.exception.AppException(com.ecommerce.product_service.exception.ErrorCode.CATEGORY_NOT_FOUND));
    }

    @Override
    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Override
    public Category updateCategory(String id, CategoryRequest categoryRequest) {
        Category existingCategory = getCategoryById(id);
        existingCategory.setName(categoryRequest.getName());
        existingCategory.setDescription(categoryRequest.getDescription());
        existingCategory = categoryRepository.save(existingCategory);
        return existingCategory;
    }

    @Override
    public void deleteCategory(String id) {
        Category existingCategory = getCategoryById(id);
        categoryRepository.delete(existingCategory);
    }

    @Override
    public void syncToElasticsearch() {
        System.out.println("syncToElasticsearch is now handled by Debezium CDC and Elasticsearch Sink Connector.");
    }


}
