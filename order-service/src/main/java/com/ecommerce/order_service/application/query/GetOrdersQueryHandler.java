package com.ecommerce.order_service.application.query;

import com.ecommerce.order_service.application.dto.OrderResponse;
import com.ecommerce.order_service.application.dto.PagedResult;
import com.ecommerce.order_service.application.port.OrderQueryPort;

public class GetOrdersQueryHandler
    implements QueryHandler<GetOrdersQuery, PagedResult<OrderResponse>> {
  private final OrderQueryPort orderQueryPort;

  public GetOrdersQueryHandler(OrderQueryPort orderQueryPort) {
    this.orderQueryPort = orderQueryPort;
  }

  @Override
  public PagedResult<OrderResponse> handle(GetOrdersQuery query) {
    return orderQueryPort.findAll(query.page(), query.size());
  }
}
