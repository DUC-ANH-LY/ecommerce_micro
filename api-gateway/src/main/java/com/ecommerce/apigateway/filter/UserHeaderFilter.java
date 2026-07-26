package com.ecommerce.apigateway.filter;

import java.util.Collection;
import java.util.stream.Collectors;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class UserHeaderFilter implements GlobalFilter, Ordered {

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    return ReactiveSecurityContextHolder.getContext()
        .map(SecurityContext::getAuthentication)
        .filter(
            authentication ->
                authentication != null
                    && authentication.isAuthenticated()
                    && authentication instanceof JwtAuthenticationToken)
        .cast(JwtAuthenticationToken.class)
        .map(
            authenticationToken -> {
              Jwt jwt = authenticationToken.getToken();
              String userId = jwt.getSubject();
              String username = jwt.getClaimAsString("preferred_username");

              Collection<String> roles =
                  authenticationToken.getAuthorities().stream()
                      .map(auth -> auth.getAuthority())
                      .collect(Collectors.toList());
              String rolesStr = String.join(",", roles);

              org.springframework.http.server.reactive.ServerHttpRequest decoratedRequest =
                  new org.springframework.http.server.reactive.ServerHttpRequestDecorator(
                      exchange.getRequest()) {
                    @Override
                    public org.springframework.http.HttpHeaders getHeaders() {
                      org.springframework.http.HttpHeaders headers =
                          new org.springframework.http.HttpHeaders();
                      headers.putAll(super.getHeaders());
                      headers.set("X-User-Id", userId != null ? userId : "");
                      headers.set("X-User-Username", username != null ? username : "");
                      headers.set("X-User-Roles", rolesStr);
                      return headers;
                    }
                  };

              return exchange.mutate().request(decoratedRequest).build();
            })
        .defaultIfEmpty(exchange)
        .flatMap(chain::filter);
  }

  @Override
  public int getOrder() {
    // Run before routing filters to ensure headers are added to the outbound request
    return -1;
  }
}
