package com.ecommerce.order_service.application.command.imp;

import com.ecommerce.order_service.application.command.interfaces.CommandHandler;
import com.ecommerce.order_service.application.command.dtos.CreateOrderCommand;
import com.ecommerce.order_service.application.exception.imp.OrderApplicationException;
import com.ecommerce.order_service.application.port.interfaces.IdentityService;
import com.ecommerce.order_service.application.port.interfaces.OrderRepository;
import com.ecommerce.order_service.application.port.interfaces.ProductServicePort;
import com.ecommerce.order_service.application.port.dtos.ProductInfo;
import com.ecommerce.order_service.application.saga.interfaces.OrderSagaOrchestratorPort;
import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.domain.model.OrderItem;
import com.ecommerce.order_service.domain.model.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class CreateOrderCommandHandler implements CommandHandler<CreateOrderCommand, Order> {

  private final OrderRepository orderRepository;
  private final ProductServicePort productServicePort;
  private final IdentityService identityService;
  private final OrderSagaOrchestratorPort sagaOrchestrator;

  public CreateOrderCommandHandler(
      OrderRepository orderRepository,
      ProductServicePort productServicePort,
      IdentityService identityService,
      OrderSagaOrchestratorPort sagaOrchestrator) {
    this.orderRepository = orderRepository;
    this.productServicePort = productServicePort;
    this.identityService = identityService;
    this.sagaOrchestrator = sagaOrchestrator;
  }

  @Override
  @Transactional
  public Order handle(CreateOrderCommand command) {
    String orderId = identityService.generateOrderId();

    List<OrderItem> domainItems = new ArrayList<>();
    BigDecimal totalAmount = BigDecimal.ZERO;

    for (var item : command.items()) {
      ProductInfo product = productServicePort.getProductById(item.productId());
      BigDecimal itemTotal = product.price().multiply(BigDecimal.valueOf(item.quantity()));
      totalAmount = totalAmount.add(itemTotal);

      domainItems.add(
          new OrderItem(null, product.id(), product.name(), item.quantity(), product.price()));
    }

    Order order =
        new Order(
            orderId,
            command.customerId(),
            domainItems,
            totalAmount,
            OrderStatus.PENDING,
            LocalDateTime.now(),
            LocalDateTime.now());

    Order savedOrder = orderRepository.save(order);

    try {
      sagaOrchestrator.startSaga(savedOrder);
    } catch (Exception e) {
      savedOrder.cancel();
      orderRepository.save(savedOrder);
      throw new OrderApplicationException(
          "Failed to start order creation saga: " + e.getMessage(), e);
    }

    return savedOrder;
  }
}
