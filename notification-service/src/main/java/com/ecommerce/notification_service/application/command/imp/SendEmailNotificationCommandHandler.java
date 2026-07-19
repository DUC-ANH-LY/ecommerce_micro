package com.ecommerce.notification_service.application.command.imp;

import com.ecommerce.notification_service.application.command.dtos.SendEmailNotificationCommand;
import com.ecommerce.notification_service.application.command.interfaces.CommandHandler;
import com.ecommerce.notification_service.application.port.dtos.CustomerDto;
import com.ecommerce.notification_service.application.port.interfaces.CustomerClientPort;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SendEmailNotificationCommandHandler
    implements CommandHandler<SendEmailNotificationCommand, Void> {

  private final CustomerClientPort customerClientPort;

  public SendEmailNotificationCommandHandler(CustomerClientPort customerClientPort) {
    this.customerClientPort = customerClientPort;
  }

  @Override
  public Void handle(SendEmailNotificationCommand command) {
    log.info(
        "Received SendEmailNotificationCommand for Order ID: {}, Customer ID: {}",
        command.orderId(),
        command.customerId());

    try {
      CustomerDto customer = customerClientPort.getCustomer(command.customerId());
      if (customer != null) {
        log.info("==================================================");
        log.info("SENDING EMAIL NOTIFICATION");
        log.info("To: {} ({})", customer.getName(), customer.getEmail());
        log.info("Subject: Order Completed - {}", command.orderId());
        log.info("Body: Dear {}, Your order {} has been successfully processed.", customer.getName(), command.orderId());
        log.info("==================================================");
      } else {
        log.error("Failed to fetch customer info for ID: {}", command.customerId());
      }
    } catch (Exception e) {
      log.error("Error processing SendEmailNotificationCommand: {}", e.getMessage(), e);
    }
    return null;
  }
}
