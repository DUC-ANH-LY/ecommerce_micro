package com.ecommerce.order_service.application.port;

import com.ecommerce.order_service.application.dto.OrderResponse;
import com.ecommerce.order_service.application.dto.PagedResult;
import java.util.Optional;

public interface OrderQueryPort {
  Optional<OrderResponse> getOrderById(String id);

  PagedResult<OrderResponse> findAll(int page, int size);
}
