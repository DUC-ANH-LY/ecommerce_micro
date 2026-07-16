package com.ecommerce.order_service.kafka;

import com.ecommerce.common.reply.InventoryReplyEvent;
import com.ecommerce.common.reply.PaymentReplyEvent;
import com.ecommerce.order_service.saga.OrderCreateSagaOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaSagaReplyConsumer {

  private final OrderCreateSagaOrchestrator sagaOrchestrator;

  @KafkaListener(topics = "inventory-replies-topic", groupId = "order-service-group")
  public void consumeInventoryReplyEvent(InventoryReplyEvent event) {
    sagaOrchestrator.handleInventoryReply(event);
  }

  @KafkaListener(topics = "payment-replies-topic", groupId = "order-service-group")
  public void consumePaymentReplyEvent(PaymentReplyEvent event) {
    sagaOrchestrator.handlePaymentReply(event);
  }
}
