package com.ecommerce.payment_service.infrastructure.messaging;

import com.ecommerce.common.command.ProcessPaymentCommand;
import com.ecommerce.common.reply.PaymentReplyEvent;
import com.ecommerce.payment_service.application.command.interfaces.CommandHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaPaymentCommandConsumer {

  private final CommandHandler<com.ecommerce.payment_service.application.command.dtos.ProcessPaymentCommand, Void> processPaymentCommandHandler;
  private final KafkaTemplate<String, Object> kafkaTemplate;

  @KafkaListener(topics = "payment-commands-topic", groupId = "payment-service-group")
  public void consumeProcessPaymentCommand(ProcessPaymentCommand command) {
    log.info("Received ProcessPaymentCommand for order: {}", command.getOrderId());

    try {
      processPaymentCommandHandler.handle(
          new com.ecommerce.payment_service.application.command.dtos.ProcessPaymentCommand(
              command.getOrderId(), command.getCustomerId(), command.getAmount()));
      log.info("Payment successfully processed for order: {}", command.getOrderId());

      PaymentReplyEvent response =
          new PaymentReplyEvent(command.getOrderId(), "SUCCESS", "Payment processed successfully");
      kafkaTemplate.send("payment-replies-topic", response);
    } catch (Exception e) {
      log.error("Failed to process payment for order: {}", command.getOrderId(), e);
      PaymentReplyEvent response =
          new PaymentReplyEvent(command.getOrderId(), "FAILED", e.getMessage());
      kafkaTemplate.send("payment-replies-topic", response);
    }
  }
}
