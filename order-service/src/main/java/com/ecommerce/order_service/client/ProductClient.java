package com.ecommerce.order_service.client;

import com.ecommerce.order_service.dto.response.ApiResponse;
import com.ecommerce.order_service.dto.response.ProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "product-service")
public interface ProductClient {

  @GetMapping("/api/products/{id}")
  ApiResponse<ProductResponse> getProductById(@PathVariable("id") String id);
}
