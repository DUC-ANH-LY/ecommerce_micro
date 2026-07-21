package com.ecommerce.order_service.application.query.interfaces;

import com.ecommerce.order_service.application.query.dtos.OrderResponse;
import com.ecommerce.order_service.application.query.dtos.PagedResult;
import java.util.Optional;

public interface OrderQueryPort {
  Optional<OrderResponse> getOrderById(String id);

  PagedResult<OrderResponse> findAll(int page, int size);
}
