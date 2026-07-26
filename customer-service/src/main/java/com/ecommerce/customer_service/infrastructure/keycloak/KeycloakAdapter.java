package com.ecommerce.customer_service.infrastructure.keycloak;

import com.ecommerce.customer_service.application.command.dtos.TokenResponse;
import com.ecommerce.customer_service.application.port.interfaces.IdentityProviderPort;
import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class KeycloakAdapter implements IdentityProviderPort {

  private final RestTemplate restTemplate;

  @Value("${keycloak.server-url:http://localhost:8087}")
  private String serverUrl;

  @Value("${keycloak.realm:ecommerce-realm}")
  private String realm;

  @Value("${keycloak.client-id:ecommerce-client}")
  private String clientId;

  @Value("${keycloak.admin.username:admin}")
  private String adminUsername;

  @Value("${keycloak.admin.password:admin}")
  private String adminPassword;

  @Override
  public TokenResponse authenticate(String username, String password) {
    String tokenUrl = String.format("%s/realms/%s/protocol/openid-connect/token", serverUrl, realm);

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

    MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
    body.add("client_id", clientId);
    body.add("grant_type", "password");
    body.add("username", username);
    body.add("password", password);

    HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

    try {
      ResponseEntity<TokenResponse> response =
          restTemplate.postForEntity(tokenUrl, request, TokenResponse.class);
      return response.getBody();
    } catch (Exception e) {
      log.error("Failed to authenticate user '{}' with Keycloak: {}", username, e.getMessage());
      throw new RuntimeException(
          "Invalid credentials or authentication failure: " + e.getMessage(), e);
    }
  }

  @Override
  public String registerUser(
      String username, String email, String password, String firstName, String lastName) {
    String adminToken = getAdminAccessToken();
    String createUserUrl = String.format("%s/admin/realms/%s/users", serverUrl, realm);

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setBearerAuth(adminToken);

    Map<String, Object> credential = new HashMap<>();
    credential.put("type", "password");
    credential.put("value", password);
    credential.put("temporary", false);

    Map<String, Object> userPayload = new HashMap<>();
    userPayload.put("username", username);
    userPayload.put("email", email);
    userPayload.put("enabled", true);
    userPayload.put("firstName", firstName);
    userPayload.put("lastName", lastName);
    userPayload.put("credentials", Collections.singletonList(credential));

    HttpEntity<Map<String, Object>> request = new HttpEntity<>(userPayload, headers);

    try {
      ResponseEntity<Void> response =
          restTemplate.postForEntity(createUserUrl, request, Void.class);
      if (response.getStatusCode() == HttpStatus.CREATED) {
        URI location = response.getHeaders().getLocation();
        if (location != null) {
          String path = location.getPath();
          String userId = path.substring(path.lastIndexOf('/') + 1);
          log.info("Successfully registered user '{}' in Keycloak with ID: {}", username, userId);
          return userId;
        }
      }
      throw new RuntimeException(
          "Keycloak user registration returned status " + response.getStatusCode());
    } catch (Exception e) {
      log.error("Failed to register user '{}' in Keycloak: {}", username, e.getMessage());
      throw new RuntimeException("Keycloak user creation failed: " + e.getMessage(), e);
    }
  }

  private String getAdminAccessToken() {
    String tokenUrl = String.format("%s/realms/master/protocol/openid-connect/token", serverUrl);

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

    MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
    body.add("client_id", "admin-cli");
    body.add("grant_type", "password");
    body.add("username", adminUsername);
    body.add("password", adminPassword);

    HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

    try {
      ResponseEntity<TokenResponse> response =
          restTemplate.postForEntity(tokenUrl, request, TokenResponse.class);
      if (response.getBody() != null) {
        return response.getBody().getAccessToken();
      }
      throw new RuntimeException("Admin token response body was null");
    } catch (Exception e) {
      log.error("Failed to obtain Keycloak admin access token: {}", e.getMessage());
      throw new RuntimeException("Failed to obtain Keycloak admin token: " + e.getMessage(), e);
    }
  }
}
