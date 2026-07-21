package com.ecommerce.notification_service.infrastructure.client;

import com.ecommerce.notification_service.application.port.dtos.CustomerDto;
import com.ecommerce.notification_service.application.port.interfaces.CustomerClientPort;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
public class CustomerClientAdapter implements CustomerClientPort {

  private final RestTemplate restTemplate;

  @Value("${services.customer-service.url}")
  private String customerServiceUrl;

  @Override
  public CustomerDto getCustomer(String customerId) {
    String url = customerServiceUrl + "/api/customers/" + customerId;
    ResponseEntity<CustomerDto> response = restTemplate.getForEntity(url, CustomerDto.class);
    if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
      return response.getBody();
    }
    return null;
  }
}
