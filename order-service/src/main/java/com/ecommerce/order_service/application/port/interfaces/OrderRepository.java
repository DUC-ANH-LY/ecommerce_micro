package com.ecommerce.order_service.application.port.interfaces;

import com.ecommerce.order_service.domain.model.Order;
import java.util.Optional;

public interface OrderRepository {
  Order save(Order order);

  Optional<Order> findById(String id);

  void delete(Order order);
}
