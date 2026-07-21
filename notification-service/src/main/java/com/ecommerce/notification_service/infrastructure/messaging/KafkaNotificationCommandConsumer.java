package com.ecommerce.notification_service.infrastructure.messaging;

import com.ecommerce.common.command.SendEmailNotificationCommand;
import com.ecommerce.notification_service.application.command.interfaces.CommandHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaNotificationCommandConsumer {

  private final CommandHandler<com.ecommerce.notification_service.application.command.dtos.SendEmailNotificationCommand, Void> sendEmailNotificationCommandHandler;

  @KafkaListener(topics = "notification-commands-topic", groupId = "notification-service-group")
  public void handleSendEmailNotificationCommand(SendEmailNotificationCommand command) {
    log.info("Received SendEmailNotificationCommand event for Order ID: {}", command.getOrderId());
    sendEmailNotificationCommandHandler.handle(
        new com.ecommerce.notification_service.application.command.dtos.SendEmailNotificationCommand(
            command.getOrderId(), command.getCustomerId()));
  }
}
