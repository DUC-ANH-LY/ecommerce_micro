package com.ecommerce.order_service.listener;

import com.ecommerce.order_service.entity.OrderItem;
import com.ecommerce.order_service.service.SequenceGeneratorService;
import jakarta.persistence.PrePersist;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class OrderItemModelListener {

  private final ObjectProvider<SequenceGeneratorService> sequenceGeneratorProvider;

  public OrderItemModelListener(
      ObjectProvider<SequenceGeneratorService> sequenceGeneratorProvider) {
    this.sequenceGeneratorProvider = sequenceGeneratorProvider;
  }

  @PrePersist
  public void onBeforePersist(OrderItem item) {
    if (item.getId() == null || item.getId().trim().isEmpty()) {
      SequenceGeneratorService sequenceGenerator = sequenceGeneratorProvider.getObject();
      long seq = sequenceGenerator.generateSequence(OrderItem.class.getSimpleName() + "_sequence");
      item.setId(String.format("ordit%016d", seq));
    }
  }
}
