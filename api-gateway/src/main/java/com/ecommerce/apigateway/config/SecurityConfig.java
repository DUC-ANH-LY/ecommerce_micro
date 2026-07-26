package com.ecommerce.apigateway.config;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

  @Bean
  public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
    http.csrf(csrf -> csrf.disable())
        .authorizeExchange(
            exchanges ->
                exchanges
                    // Public routes (Swagger/OAS and Actuator)
                    .pathMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-resources/**", "/actuator/**")
                    .permitAll()
                    // Public Product/Category GET requests
                    .pathMatchers(HttpMethod.GET, "/api/products/**", "/api/categories/**")
                    .permitAll()

                    // Admin only routes for Product/Category mutations
                    .pathMatchers(HttpMethod.POST, "/api/products/**", "/api/categories/**")
                    .hasRole("ADMIN")
                    .pathMatchers(HttpMethod.PUT, "/api/products/**", "/api/categories/**")
                    .hasRole("ADMIN")
                    .pathMatchers(HttpMethod.DELETE, "/api/products/**", "/api/categories/**")
                    .hasRole("ADMIN")

                    // Public Customer registration / authentication endpoints
                    .pathMatchers(
                        HttpMethod.POST, "/api/customers/register", "/api/customers/login")
                    .permitAll()
                    .pathMatchers("/api/auth/**")
                    .permitAll()

                    // Customer / User routes
                    .pathMatchers("/api/orders/**", "/api/customers/**")
                    .hasAnyRole("USER", "ADMIN")

                    // Inventory management: Admin only
                    .pathMatchers("/api/inventory/**")
                    .hasRole("ADMIN")

                    // Everything else requires authentication
                    .anyExchange()
                    .authenticated())
        .oauth2ResourceServer(
            oauth ->
                oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
    return http.build();
  }

  private Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter() {
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(new KeycloakGrantedAuthoritiesConverter());
    return new ReactiveJwtAuthenticationConverterAdapter(converter);
  }

  private static class KeycloakGrantedAuthoritiesConverter
      implements Converter<Jwt, Collection<GrantedAuthority>> {
    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
      Map<String, Object> realmAccess = jwt.getClaim("realm_access");
      if (realmAccess == null || realmAccess.isEmpty()) {
        return Collections.emptyList();
      }

      @SuppressWarnings("unchecked")
      List<String> roles = (List<String>) realmAccess.get("roles");
      if (roles == null) {
        return Collections.emptyList();
      }

      return roles.stream()
          .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
          .collect(Collectors.toList());
    }
  }
}
