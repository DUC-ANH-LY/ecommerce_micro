package com.ecommerce.product_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

  @Value("${services.inventory-service.url:http://localhost:8090}")
  private String inventoryServiceUrl;

  @Bean
  @LoadBalanced
  public RestClient.Builder restClientBuilder() {
    return RestClient.builder();
  }

  @Bean
  public RestClient inventoryServiceRestClient(RestClient.Builder builder) {
    return builder.baseUrl(inventoryServiceUrl).build();
  }
}
