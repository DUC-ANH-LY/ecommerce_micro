package com.ecommerce.order_service.application.query;

public interface QueryHandler<Q, R> {
  R handle(Q query);
}
