package com.ecommerce.apigateway.controller;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Fallback endpoints invoked by the Spring Cloud Gateway CircuitBreaker filter when a downstream
 * service is unavailable or the circuit is OPEN.
 */
@RestController
public class FallbackController {

  private static final String CB_HEADER = "X-Circuit-Breaker";
  private static final String CB_VALUE = "open";

  @RequestMapping("/fallback/product-service")
  public Mono<ResponseEntity<Map<String, Object>>> productServiceFallback(
      ServerWebExchange exchange) {
    return buildFallback(exchange, "product-service");
  }

  @RequestMapping("/fallback/order-service")
  public Mono<ResponseEntity<Map<String, Object>>> orderServiceFallback(
      ServerWebExchange exchange) {
    return buildFallback(exchange, "order-service");
  }

  @RequestMapping("/fallback/inventory-service")
  public Mono<ResponseEntity<Map<String, Object>>> inventoryServiceFallback(
      ServerWebExchange exchange) {
    return buildFallback(exchange, "inventory-service");
  }

  @RequestMapping("/fallback/customer-service")
  public Mono<ResponseEntity<Map<String, Object>>> customerServiceFallback(
      ServerWebExchange exchange) {
    return buildFallback(exchange, "customer-service");
  }

  private Mono<ResponseEntity<Map<String, Object>>> buildFallback(
      ServerWebExchange exchange, String serviceName) {
    String originalPath =
        exchange.getAttribute("org.springframework.cloud.gateway.support.ServerWebExchangeUtils.gatewayOriginalRequestUrl") != null
            ? exchange
                .getAttribute("org.springframework.cloud.gateway.support.ServerWebExchangeUtils.gatewayOriginalRequestUrl")
                .toString()
            : exchange.getRequest().getPath().value();

    Map<String, Object> body =
        Map.of(
            "timestamp", Instant.now().toString(),
            "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
            "error", "Service Unavailable",
            "message",
                "The "
                    + serviceName
                    + " is currently unavailable. Please try again later.",
            "service", serviceName,
            "path", originalPath);

    return Mono.just(
        ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .header(CB_HEADER, CB_VALUE)
            .body(body));
  }
}
