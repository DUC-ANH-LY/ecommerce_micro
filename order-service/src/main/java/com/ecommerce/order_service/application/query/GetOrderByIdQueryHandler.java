package com.ecommerce.order_service.application.query;

import com.ecommerce.order_service.application.dto.OrderResponse;
import com.ecommerce.order_service.application.exception.OrderApplicationException;
import com.ecommerce.order_service.application.port.OrderQueryPort;

public class GetOrderByIdQueryHandler implements QueryHandler<GetOrderByIdQuery, OrderResponse> {
  private final OrderQueryPort orderQueryPort;

  public GetOrderByIdQueryHandler(OrderQueryPort orderQueryPort) {
    this.orderQueryPort = orderQueryPort;
  }

  @Override
  public OrderResponse handle(GetOrderByIdQuery query) {
    return orderQueryPort
        .getOrderById(query.id())
        .orElseThrow(
            () ->
                new OrderApplicationException(
                    "Order not found with id: " + query.id()));
  }
}
