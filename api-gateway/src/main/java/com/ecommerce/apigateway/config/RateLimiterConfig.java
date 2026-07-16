package com.ecommerce.apigateway.config;

import java.net.InetSocketAddress;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import reactor.core.publisher.Mono;

@Configuration
public class RateLimiterConfig {

  @Bean
  public KeyResolver userKeyResolver() {
    return exchange ->
        exchange
            .getPrincipal()
            .filter(principal -> principal instanceof JwtAuthenticationToken)
            .cast(JwtAuthenticationToken.class)
            .map(jwtToken -> "user:" + jwtToken.getToken().getClaimAsString("preferred_username"))
            .switchIfEmpty(
                Mono.justOrEmpty(exchange.getRequest().getRemoteAddress())
                    .map(InetSocketAddress::getHostString)
                    .map(ip -> "ip:" + ip))
            .defaultIfEmpty("anonymous");
  }
}
