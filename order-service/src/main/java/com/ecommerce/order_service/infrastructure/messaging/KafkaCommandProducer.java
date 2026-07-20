package com.ecommerce.order_service.infrastructure.messaging;

import com.ecommerce.common.command.CheckInventoryCommand;
import com.ecommerce.common.command.DeductInventoryCommand;
import com.ecommerce.common.command.ProcessPaymentCommand;
import com.ecommerce.common.command.RefundInventoryCommand;
import com.ecommerce.common.command.SendEmailNotificationCommand;
import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.order_service.application.port.dtos.InventoryItemInfo;
import com.ecommerce.order_service.application.port.interfaces.SagaMessageProducerPort;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KafkaCommandProducer implements SagaMessageProducerPort {

  private final KafkaTemplate<String, Object> kafkaTemplate;

  @Override
  public void sendCheckInventoryCommand(String orderId, List<InventoryItemInfo> items) {
    List<InventoryItemRequest> requests =
        items.stream()
            .map(item -> new InventoryItemRequest(item.productId(), item.quantity()))
            .toList();
    CheckInventoryCommand command = new CheckInventoryCommand(orderId, requests);
    kafkaTemplate.send("inventory-check-commands-topic", command);
  }

  @Override
  public void sendProcessPaymentCommand(String orderId, String customerId, BigDecimal totalAmount) {
    ProcessPaymentCommand command = new ProcessPaymentCommand(orderId, customerId, totalAmount);
    kafkaTemplate.send("payment-commands-topic", command);
  }

  @Override
  public void sendDeductInventoryCommand(String orderId, List<InventoryItemInfo> items) {
    List<InventoryItemRequest> requests =
        items.stream()
            .map(item -> new InventoryItemRequest(item.productId(), item.quantity()))
            .toList();
    DeductInventoryCommand command = new DeductInventoryCommand(orderId, requests);
    kafkaTemplate.send("inventory-deduct-commands-topic", command);
  }

  @Override
  public void sendRefundInventoryCommand(String orderId, List<InventoryItemInfo> items) {
    List<InventoryItemRequest> requests =
        items.stream()
            .map(item -> new InventoryItemRequest(item.productId(), item.quantity()))
            .toList();
    RefundInventoryCommand command = new RefundInventoryCommand(orderId, requests);
    kafkaTemplate.send("inventory-refund-commands-topic", command);
  }

  @Override
  public void sendSendEmailNotificationCommand(String orderId, String customerId) {
    SendEmailNotificationCommand command = new SendEmailNotificationCommand(orderId, customerId);
    kafkaTemplate.send("notification-commands-topic", command);
  }
}
