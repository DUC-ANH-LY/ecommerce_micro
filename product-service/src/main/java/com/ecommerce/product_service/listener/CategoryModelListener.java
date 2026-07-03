package com.ecommerce.product_service.listener;

import com.ecommerce.product_service.entity.Category;
import com.ecommerce.product_service.service.SequenceGeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.mapping.event.AbstractMongoEventListener;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CategoryModelListener extends AbstractMongoEventListener<Category> {

    private final SequenceGeneratorService sequenceGenerator;

    @Override
    public void onBeforeConvert(BeforeConvertEvent<Category> event) {
        if (event.getSource().getId() == null || event.getSource().getId().trim().isEmpty()) {
            long seq = sequenceGenerator.generateSequence(Category.class.getSimpleName() + "_sequence");
            event.getSource().setId(String.format("cat%014d", seq));
        }
    }
}
