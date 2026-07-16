package com.ecommerce.payment_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI paymentServiceOpenAPI() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Payment Service API")
                .description("REST API for managing product payment levels")
                .version("v0.0.1"));
  }
}
