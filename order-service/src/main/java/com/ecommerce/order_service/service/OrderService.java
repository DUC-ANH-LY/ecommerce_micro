package com.ecommerce.order_service.service;

import com.ecommerce.order_service.dto.request.OrderRequest;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderStatus;
import org.springframework.data.domain.Page;

public interface OrderService {
  Order createOrder(OrderRequest request);

  Order getOrderById(String id);

  Page<Order> getOrders(int page, int size);

  Order updateOrderStatus(String id, OrderStatus status);

  void deleteOrder(String id);
}
