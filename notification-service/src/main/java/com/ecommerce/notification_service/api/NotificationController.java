package com.ecommerce.notification_service.api;

import com.ecommerce.notification_service.api.dtos.SendEmailRequest;
import com.ecommerce.notification_service.application.command.dtos.SendEmailNotificationCommand;
import com.ecommerce.notification_service.application.command.interfaces.CommandHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/notifications")
public class NotificationController {

  private final CommandHandler<SendEmailNotificationCommand, Void> sendEmailNotificationCommandHandler;

  @PostMapping("/send-email")
  public ResponseEntity<String> sendEmail(@RequestBody SendEmailRequest request) {
    log.info("REST request to send email for orderId: {}, customerId: {}",
        request.orderId(), request.customerId());

    sendEmailNotificationCommandHandler.handle(
        new SendEmailNotificationCommand(request.orderId(), request.customerId()));

    return ResponseEntity.ok("Email notification triggered successfully for order: " + request.orderId());
  }
}
