package com.ecommerce.product_service.infrastructure.persistence.listener;

import com.ecommerce.product_service.infrastructure.persistence.CategoryMongoEntity;
import com.ecommerce.product_service.infrastructure.persistence.SequenceGeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.mapping.event.AbstractMongoEventListener;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CategoryModelListener extends AbstractMongoEventListener<CategoryMongoEntity> {

  private final SequenceGeneratorService sequenceGenerator;

  @Override
  public void onBeforeConvert(BeforeConvertEvent<CategoryMongoEntity> event) {
    if (event.getSource().getId() == null || event.getSource().getId().trim().isEmpty()) {
      long seq =
          sequenceGenerator.generateSequence(
              CategoryMongoEntity.class.getSimpleName() + "_sequence");
      event.getSource().setId(String.format("cat%014d", seq));
    }
  }
}
