package com.ecommerce.order_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

  @Value("${services.product-service.url:http://localhost:8080}")
  private String productServiceUrl;

  @Value("${services.inventory-service.url:http://localhost:8090}")
  private String inventoryServiceUrl;

  @Bean
  public RestClient productServiceRestClient() {
    return RestClient.builder().baseUrl(productServiceUrl).build();
  }

  @Bean
  public RestClient inventoryServiceRestClient() {
    return RestClient.builder().baseUrl(inventoryServiceUrl).build();
  }
}
