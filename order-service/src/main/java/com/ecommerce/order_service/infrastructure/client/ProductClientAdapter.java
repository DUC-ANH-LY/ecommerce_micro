package com.ecommerce.order_service.infrastructure.client;

import com.ecommerce.order_service.application.port.dtos.ProductInfo;
import com.ecommerce.order_service.application.port.interfaces.ProductServicePort;
import com.ecommerce.order_service.infrastructure.client.dto.ProductResponse;
import com.ecommerce.order_service.infrastructure.exception.AppException;
import com.ecommerce.order_service.infrastructure.exception.ErrorCode;
import com.ecommerce.order_service.infrastructure.web.dto.response.ApiResponse;
import org.springframework.stereotype.Component;

@Component
public class ProductClientAdapter implements ProductServicePort {

  private final ProductClient productClient;

  public ProductClientAdapter(ProductClient productClient) {
    this.productClient = productClient;
  }

  @Override
  public ProductInfo getProductById(String id) {
    try {
      ApiResponse<ProductResponse> response = productClient.getProductById(id);
      if (response == null || response.getData() == null) {
        throw new AppException(ErrorCode.PRODUCT_NOT_FOUND);
      }
      ProductResponse data = response.getData();
      return new ProductInfo(data.getId(), data.getName(), data.getPrice());
    } catch (Exception e) {
      if (e instanceof AppException) {
        throw (AppException) e;
      }
      throw new AppException(ErrorCode.PRODUCT_SERVICE_ERROR);
    }
  }
}
