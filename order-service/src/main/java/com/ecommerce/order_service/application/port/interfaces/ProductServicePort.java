package com.ecommerce.order_service.application.port.interfaces;

import com.ecommerce.order_service.application.port.dtos.ProductInfo;

public interface ProductServicePort {
  ProductInfo getProductById(String id);
}
