package com.ecommerce.customer_service.application.port.interfaces;

import com.ecommerce.customer_service.application.command.dtos.TokenResponse;

public interface IdentityProviderPort {
  String registerUser(
      String username, String email, String password, String firstName, String lastName);

  TokenResponse authenticate(String username, String password);
}
