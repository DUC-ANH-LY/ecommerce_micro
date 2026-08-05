package com.ecommerce.notification_service.application.command.imp;

import com.ecommerce.notification_service.application.command.dtos.SendEmailNotificationCommand;
import com.ecommerce.notification_service.application.command.interfaces.CommandHandler;
import com.ecommerce.notification_service.application.port.dtos.CustomerDto;
import com.ecommerce.notification_service.application.port.interfaces.CustomerClientPort;
import com.ecommerce.notification_service.application.port.interfaces.EmailSenderPort;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SendEmailNotificationCommandHandler
    implements CommandHandler<SendEmailNotificationCommand, Void> {

  private final CustomerClientPort customerClientPort;
  private final EmailSenderPort emailSenderPort;

  public SendEmailNotificationCommandHandler(
      CustomerClientPort customerClientPort, EmailSenderPort emailSenderPort) {
    this.customerClientPort = customerClientPort;
    this.emailSenderPort = emailSenderPort;
  }

  @Override
  public Void handle(SendEmailNotificationCommand command) {
    log.info(
        "Processing SendEmailNotificationCommand for Order ID: {}, Customer ID: {}",
        command.orderId(),
        command.customerId());

    try {
      CustomerDto customer = customerClientPort.getCustomer(command.customerId());
      if (customer == null) {
        log.error("Customer not found for ID: {}, skipping email.", command.customerId());
        return null;
      }

      String subject = String.format("Order Confirmation - %s", command.orderId());
      String body =
          String.format(
              """
              Dear %s,

              Thank you for your order! We are pleased to confirm that your order has been successfully placed.

              Order Details:
              - Order ID : %s
              - Status   : Successfully Processed

              We will notify you once your order is shipped.

              Best regards,
              The Ecommerce Team
              """,
              customer.getName(),
              command.orderId());

      emailSenderPort.sendEmail(customer.getEmail(), subject, body);

      log.info(
          "Order confirmation email sent to {} for Order ID: {}",
          customer.getEmail(),
          command.orderId());

    } catch (Exception e) {
      log.error(
          "Error sending email notification for Order ID {}: {}", command.orderId(), e.getMessage(), e);
    }

    return null;
  }
}
