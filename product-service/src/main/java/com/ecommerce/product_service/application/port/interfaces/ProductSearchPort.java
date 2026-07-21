package com.ecommerce.product_service.application.port.interfaces;

import com.ecommerce.product_service.application.port.dtos.SearchResult;

public interface ProductSearchPort {
  SearchResult search(String keyword, int page, int size);
}
