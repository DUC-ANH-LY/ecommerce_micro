package com.ecommerce.notification_service.infrastructure.config;

import com.ecommerce.notification_service.application.command.dtos.SendEmailNotificationCommand;
import com.ecommerce.notification_service.application.command.imp.SendEmailNotificationCommandHandler;
import com.ecommerce.notification_service.application.command.interfaces.CommandHandler;
import com.ecommerce.notification_service.application.port.interfaces.CustomerClientPort;
import com.ecommerce.notification_service.application.port.interfaces.EmailSenderPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationConfig {

  @Bean
  public CommandHandler<SendEmailNotificationCommand, Void> sendEmailNotificationCommandHandler(
      CustomerClientPort customerClientPort, EmailSenderPort emailSenderPort) {
    return new SendEmailNotificationCommandHandler(customerClientPort, emailSenderPort);
  }
}
