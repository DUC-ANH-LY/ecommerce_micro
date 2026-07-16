package com.ecommerce.order_service.application.command;

import com.ecommerce.order_service.application.exception.OrderApplicationException;
import com.ecommerce.order_service.application.port.IdentityService;
import com.ecommerce.order_service.application.port.OrderSagaOrchestratorPort;
import com.ecommerce.order_service.application.port.ProductInfo;
import com.ecommerce.order_service.application.port.ProductServicePort;
import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.domain.model.OrderItem;
import com.ecommerce.order_service.domain.model.OrderStatus;
import com.ecommerce.order_service.domain.repository.OrderRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
