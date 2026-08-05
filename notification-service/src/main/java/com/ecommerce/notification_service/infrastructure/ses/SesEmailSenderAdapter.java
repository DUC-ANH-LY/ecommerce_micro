package com.ecommerce.notification_service.infrastructure.ses;

import com.ecommerce.notification_service.application.port.interfaces.EmailSenderPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.Body;
import software.amazon.awssdk.services.sesv2.model.Content;
import software.amazon.awssdk.services.sesv2.model.Destination;
import software.amazon.awssdk.services.sesv2.model.EmailContent;
import software.amazon.awssdk.services.sesv2.model.Message;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SesV2Exception;

@Slf4j
@Component
@RequiredArgsConstructor
public class SesEmailSenderAdapter implements EmailSenderPort {

  private final SesV2Client sesV2Client;

  @Value("${aws.ses.from-email}")
  private String fromEmail;

  @Override
  public void sendEmail(String to, String subject, String body) {
    log.info("Sending email via AWS SES to: {}", to);

    try {
      SendEmailRequest request =
          SendEmailRequest.builder()
              .fromEmailAddress(fromEmail)
              .destination(Destination.builder().toAddresses(to).build())
              .content(
                  EmailContent.builder()
                      .simple(
                          Message.builder()
                              .subject(
                                  Content.builder().data(subject).charset("UTF-8").build())
                              .body(
                                  Body.builder()
                                      .text(
                                          Content.builder()
                                              .data(body)
                                              .charset("UTF-8")
                                              .build())
                                      .build())
                              .build())
                      .build())
              .build();

      sesV2Client.sendEmail(request);
      log.info("Email sent successfully via AWS SES to: {}", to);

    } catch (SesV2Exception e) {
      log.error("AWS SES error sending email to {}: {} ({})", to, e.getMessage(), e.awsErrorDetails().errorCode());
      throw new RuntimeException("Failed to send email via AWS SES: " + e.getMessage(), e);
    } catch (Exception e) {
      log.error("Unexpected error sending email to {}: {}", to, e.getMessage());
      throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
    }
  }
}
