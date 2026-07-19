package com.ecommerce.order_service.infrastructure.persistence;

import com.ecommerce.order_service.application.port.interfaces.IdentityService;
import org.springframework.stereotype.Component;

@Component
public class IdentityServiceImpl implements IdentityService {

  private final SequenceGeneratorService sequenceGeneratorService;

  public IdentityServiceImpl(SequenceGeneratorService sequenceGeneratorService) {
    this.sequenceGeneratorService = sequenceGeneratorService;
  }

  @Override
  public String generateOrderId() {
    long seq = sequenceGeneratorService.generateSequence("Order_sequence");
    return String.format("ord%016d", seq);
  }
}
