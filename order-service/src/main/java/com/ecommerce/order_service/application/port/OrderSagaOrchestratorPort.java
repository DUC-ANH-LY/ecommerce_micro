package com.ecommerce.order_service.application.port;

import com.ecommerce.order_service.domain.model.Order;

public interface OrderSagaOrchestratorPort {
  void startSaga(Order order);
}
