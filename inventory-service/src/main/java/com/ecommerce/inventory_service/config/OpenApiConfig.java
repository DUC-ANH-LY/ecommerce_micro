package com.ecommerce.inventory_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI inventoryServiceOpenAPI() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Inventory Service API")
                .description("REST API for managing product inventory levels")
                .version("v0.0.1"));
  }
}
