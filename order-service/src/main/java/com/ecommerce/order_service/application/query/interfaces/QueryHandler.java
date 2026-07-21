package com.ecommerce.order_service.application.query.interfaces;

public interface QueryHandler<Q, R> {
  R handle(Q query);
}
