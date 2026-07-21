package com.ecommerce.order_service.application.query.imp;

import com.ecommerce.order_service.application.query.dtos.GetOrderByIdQuery;
import com.ecommerce.order_service.application.query.dtos.OrderResponse;
import com.ecommerce.order_service.application.exception.imp.OrderApplicationException;
import com.ecommerce.order_service.application.query.interfaces.OrderQueryPort;
import com.ecommerce.order_service.application.query.interfaces.QueryHandler;

public class GetOrderByIdQueryHandler implements QueryHandler<GetOrderByIdQuery, OrderResponse> {
  private final OrderQueryPort orderQueryPort;

  public GetOrderByIdQueryHandler(OrderQueryPort orderQueryPort) {
    this.orderQueryPort = orderQueryPort;
  }

  @Override
  public OrderResponse handle(GetOrderByIdQuery query) {
    return orderQueryPort
        .getOrderById(query.id())
        .orElseThrow(() -> new OrderApplicationException("Order not found with id: " + query.id()));
  }
}
