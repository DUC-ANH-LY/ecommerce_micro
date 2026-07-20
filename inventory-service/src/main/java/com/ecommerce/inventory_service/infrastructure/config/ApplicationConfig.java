package com.ecommerce.inventory_service.infrastructure.config;

import com.ecommerce.inventory_service.application.command.dtos.*;
import com.ecommerce.inventory_service.application.command.imp.*;
import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import com.ecommerce.inventory_service.application.port.interfaces.InventoryRepository;
import com.ecommerce.inventory_service.application.query.dtos.*;
import com.ecommerce.inventory_service.application.query.imp.*;
import com.ecommerce.inventory_service.application.query.interfaces.InventoryQueryPort;
import com.ecommerce.inventory_service.application.query.interfaces.QueryHandler;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.ecommerce.inventory_service.infrastructure.lock.DistributedLockCommandHandlerDecorator;
import com.ecommerce.inventory_service.infrastructure.persistence.TransactionalCommandHandlerDecorator;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class ApplicationConfig {

  @Bean
  public CommandHandler<CheckAndDeductCommand, Void> checkAndDeductCommandHandler(
      InventoryRepository inventoryRepository, TransactionTemplate transactionTemplate) {
    CheckAndDeductCommandHandler rawHandler = new CheckAndDeductCommandHandler(inventoryRepository);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }

  @Bean
  public CommandHandler<CheckInventoryCommand, Void> checkInventoryCommandHandler(
      InventoryRepository inventoryRepository,
      TransactionTemplate transactionTemplate,
      StringRedisTemplate redisTemplate) {
    CheckInventoryCommandHandler rawHandler = new CheckInventoryCommandHandler(inventoryRepository);
    CommandHandler<CheckInventoryCommand, Void> transactionalHandler =
        new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
    return new DistributedLockCommandHandlerDecorator<>(
        transactionalHandler,
        redisTemplate,
        command -> command.items().stream()
            .map(com.ecommerce.common.dto.InventoryItemRequest::getProductId)
            .toList(),
        5000,
        2000);
  }

  @Bean
  public CommandHandler<DeductInventoryCommand, Void> deductInventoryCommandHandler(
      InventoryRepository inventoryRepository, TransactionTemplate transactionTemplate) {
    DeductInventoryCommandHandler rawHandler = new DeductInventoryCommandHandler(inventoryRepository);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }

  @Bean
  public CommandHandler<RefundInventoryCommand, Void> refundInventoryCommandHandler(
      InventoryRepository inventoryRepository, TransactionTemplate transactionTemplate) {
    RefundInventoryCommandHandler rawHandler = new RefundInventoryCommandHandler(inventoryRepository);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }

  @Bean
  public CommandHandler<UpdateStockCommand, Void> updateStockCommandHandler(
      InventoryRepository inventoryRepository, TransactionTemplate transactionTemplate) {
    UpdateStockCommandHandler rawHandler = new UpdateStockCommandHandler(inventoryRepository);
    return new TransactionalCommandHandlerDecorator<>(rawHandler, transactionTemplate);
  }

  @Bean
  public QueryHandler<GetStockQuery, InventoryResponse> getStockQueryHandler(
      InventoryQueryPort inventoryQueryPort) {
    return new GetStockQueryHandler(inventoryQueryPort);
  }

  @Bean
  public QueryHandler<GetStocksQuery, List<InventoryResponse>> getStocksQueryHandler(
      InventoryQueryPort inventoryQueryPort) {
    return new GetStocksQueryHandler(inventoryQueryPort);
  }
}
