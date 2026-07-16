package com.ecommerce.order_service.infrastructure.persistence;

import com.ecommerce.order_service.application.port.IdentityService;
import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.service.SequenceGeneratorService;
import org.springframework.stereotype.Component;

@Component
public class IdentityServiceImpl implements IdentityService {

  private final SequenceGeneratorService sequenceGeneratorService;

  public IdentityServiceImpl(SequenceGeneratorService sequenceGeneratorService) {
    this.sequenceGeneratorService = sequenceGeneratorService;
  }

  @Override
  public String generateOrderId() {
    long seq =
        sequenceGeneratorService.generateSequence(Order.class.getSimpleName() + "_sequence");
    return String.format("ord%016d", seq);
  }
}
