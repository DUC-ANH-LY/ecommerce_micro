package com.ecommerce.order_service.listener;

import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.service.SequenceGeneratorService;
import jakarta.persistence.PrePersist;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class OrderModelListener {

  private final ObjectProvider<SequenceGeneratorService> sequenceGeneratorProvider;

  public OrderModelListener(ObjectProvider<SequenceGeneratorService> sequenceGeneratorProvider) {
    this.sequenceGeneratorProvider = sequenceGeneratorProvider;
  }

  @PrePersist
  public void onBeforePersist(Order order) {
    if (order.getId() == null || order.getId().trim().isEmpty()) {
      SequenceGeneratorService sequenceGenerator = sequenceGeneratorProvider.getObject();
      long seq = sequenceGenerator.generateSequence(Order.class.getSimpleName() + "_sequence");
      order.setId(String.format("ord%016d", seq));
    }
  }
}
