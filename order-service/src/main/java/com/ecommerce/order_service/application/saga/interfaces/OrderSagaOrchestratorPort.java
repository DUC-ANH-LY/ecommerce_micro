package com.ecommerce.order_service.application.saga.interfaces;

import com.ecommerce.order_service.domain.model.Order;

public interface OrderSagaOrchestratorPort {
  void startSaga(Order order);
}
