package com.ecommerce.order_service.application.query.imp;

import com.ecommerce.order_service.application.query.dtos.GetOrdersQuery;
import com.ecommerce.order_service.application.query.dtos.OrderResponse;
import com.ecommerce.order_service.application.query.dtos.PagedResult;
import com.ecommerce.order_service.application.query.interfaces.OrderQueryPort;
import com.ecommerce.order_service.application.query.interfaces.QueryHandler;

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
