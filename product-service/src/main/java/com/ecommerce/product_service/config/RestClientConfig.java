package com.ecommerce.product_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

  @Value("${services.inventory-service.url:http://localhost:8090}")
  private String inventoryServiceUrl;

  @Bean
  public RestClient inventoryServiceRestClient() {
    return RestClient.builder().baseUrl(inventoryServiceUrl).build();
  }
}
