package com.ecommerce.notification_service.kafka;

import com.ecommerce.common.command.SendEmailNotificationCommand;
import com.ecommerce.notification_service.dto.CustomerDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.ResponseEntity;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaNotificationCommandConsumer {

  private final RestTemplate restTemplate;

  @Value("${services.customer-service.url}")
  private String customerServiceUrl;

  @KafkaListener(topics = "notification-commands-topic", groupId = "notification-service-group")
  public void handleSendEmailNotificationCommand(SendEmailNotificationCommand command) {
    log.info("Received SendEmailNotificationCommand for Order ID: {}, Customer ID: {}", command.getOrderId(), command.getCustomerId());

    try {
      String url = customerServiceUrl + "/api/customers/" + command.getCustomerId();
      ResponseEntity<CustomerDto> response = restTemplate.getForEntity(url, CustomerDto.class);

      if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
        CustomerDto customer = response.getBody();
        log.info("==================================================");
        log.info("SENDING EMAIL NOTIFICATION");
        log.info("To: {} ({})", customer.getName(), customer.getEmail());
        log.info("Subject: Order Completed - {}", command.getOrderId());
        log.info("Body: Dear {}, Your order {} has been successfully processed.", customer.getName(), command.getOrderId());
        log.info("==================================================");
      } else {
        log.error("Failed to fetch customer info for ID: {}", command.getCustomerId());
      }
    } catch (Exception e) {
      log.error("Error processing SendEmailNotificationCommand: {}", e.getMessage(), e);
    }
  }
}
