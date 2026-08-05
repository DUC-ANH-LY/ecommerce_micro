package com.ecommerce.notification_service.application.port.interfaces;

public interface EmailSenderPort {

  /**
   * Sends a plain-text email.
   *
   * @param to recipient email address
   * @param subject email subject
   * @param body email body (plain text)
   */
  void sendEmail(String to, String subject, String body);
}
