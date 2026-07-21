package com.ecommerce.order_service.infrastructure.config;

import com.ecommerce.order_service.application.command.dtos.*;
import com.ecommerce.order_service.application.command.imp.*;
import com.ecommerce.order_service.application.command.interfaces.*;
import com.ecommerce.order_service.application.port.interfaces.*;
import com.ecommerce.order_service.application.query.imp.GetOrderByIdQueryHandler;
import com.ecommerce.order_service.application.query.imp.GetOrdersQueryHandler;
import com.ecommerce.order_service.application.query.interfaces.OrderQueryPort;
import com.ecommerce.order_service.application.saga.imp.OrderCreateSagaOrchestrator;
import com.ecommerce.order_service.application.saga.interfaces.OrderSagaOrchestratorPort;
import com.ecommerce.order_service.domain.model.Order;
import com.ecommerce.order_service.infrastructure.persistence.TransactionalCommandHandlerDecorator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class ApplicationConfig {

  @Bean
  public CommandHandler<CompleteOrderCommand, Order> completeOrderCommandHandler(
      OrderRepository orderRepository, TransactionTemplate transactionTemplate) {
    CompleteOrderCommandHandler rawHandler = new CompleteOrderCommandHandler(orderRepository);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }

  @Bean
  public CommandHandler<DeleteOrderCommand, Void> deleteOrderCommandHandler(
      OrderRepository orderRepository, TransactionTemplate transactionTemplate) {
    DeleteOrderCommandHandler rawHandler = new DeleteOrderCommandHandler(orderRepository);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }

  @Bean
  public CommandHandler<CancelOrderCommand, Order> cancelOrderCommandHandler(
      OrderRepository orderRepository, TransactionTemplate transactionTemplate) {
    CancelOrderCommandHandler rawHandler = new CancelOrderCommandHandler(orderRepository);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }

  @Bean
  public OrderSagaOrchestratorPort orderSagaOrchestrator(
      OrderRepository orderRepository,
      SagaMessageProducerPort messageProducer,
      CommandHandler<CompleteOrderCommand, Order> completeOrderCommandHandler,
      CommandHandler<CancelOrderCommand, Order> cancelOrderCommandHandler) {
    return new OrderCreateSagaOrchestrator(
        orderRepository, messageProducer, completeOrderCommandHandler, cancelOrderCommandHandler);
  }

  @Bean
  public CommandHandler<CreateOrderCommand, Order> createOrderCommandHandler(
      OrderRepository orderRepository,
      ProductServicePort productServicePort,
      IdentityService identityService,
      OrderSagaOrchestratorPort sagaOrchestrator,
      TransactionTemplate transactionTemplate) {
    CreateOrderCommandHandler rawHandler =
        new CreateOrderCommandHandler(
            orderRepository, productServicePort, identityService, sagaOrchestrator);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }

  @Bean
  public GetOrderByIdQueryHandler getOrderByIdQueryHandler(OrderQueryPort orderQueryPort) {
    return new GetOrderByIdQueryHandler(orderQueryPort);
  }

  @Bean
  public GetOrdersQueryHandler getOrdersQueryHandler(OrderQueryPort orderQueryPort) {
    return new GetOrdersQueryHandler(orderQueryPort);
  }
}
