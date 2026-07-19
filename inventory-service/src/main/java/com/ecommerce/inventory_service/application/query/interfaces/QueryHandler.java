package com.ecommerce.inventory_service.application.query.interfaces;

public interface QueryHandler<Q, R> {
  R handle(Q query);
}
