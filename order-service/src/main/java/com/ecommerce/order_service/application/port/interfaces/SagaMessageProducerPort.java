package com.ecommerce.order_service.application.port.interfaces;

import com.ecommerce.order_service.application.port.dtos.InventoryItemInfo;
import java.math.BigDecimal;
import java.util.List;

public interface SagaMessageProducerPort {
  void sendCheckInventoryCommand(String orderId, List<InventoryItemInfo> items);

  void sendProcessPaymentCommand(String orderId, String customerId, BigDecimal totalAmount);

  void sendDeductInventoryCommand(String orderId, List<InventoryItemInfo> items);

  void sendRefundInventoryCommand(String orderId, List<InventoryItemInfo> items);

  void sendSendEmailNotificationCommand(String orderId, String customerId);
}
