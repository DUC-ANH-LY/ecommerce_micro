package com.ecommerce.customer_service.application.command.imp;

import com.ecommerce.customer_service.application.command.dtos.LoginRequest;
import com.ecommerce.customer_service.application.command.dtos.TokenResponse;
import com.ecommerce.customer_service.application.command.interfaces.CommandHandler;
import com.ecommerce.customer_service.application.port.interfaces.IdentityProviderPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoginCustomerCommandHandler implements CommandHandler<LoginRequest, TokenResponse> {

  private final IdentityProviderPort identityProviderPort;

  @Override
  public TokenResponse handle(LoginRequest request) {
    log.info("Processing login request for user: {}", request.getUsername());
    return identityProviderPort.authenticate(request.getUsername(), request.getPassword());
  }
}
