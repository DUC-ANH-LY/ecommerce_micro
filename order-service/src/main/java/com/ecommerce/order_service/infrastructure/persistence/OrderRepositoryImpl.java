package com.ecommerce.order_service.infrastructure.persistence;

import com.ecommerce.order_service.application.query.dtos.OrderItemResponse;
import com.ecommerce.order_service.application.query.dtos.OrderResponse;
import com.ecommerce.order_service.application.query.dtos.PagedResult;
import com.ecommerce.order_service.application.query.interfaces.OrderQueryPort;
import com.ecommerce.order_service.application.port.interfaces.OrderRepository;
import com.ecommerce.order_service.domain.model.Order;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepositoryImpl implements OrderRepository, OrderQueryPort {

  private final OrderJpaRepository orderJpaRepository;
  private final OrderPersistenceMapper mapper;

  public OrderRepositoryImpl(OrderJpaRepository orderJpaRepository, OrderPersistenceMapper mapper) {
    this.orderJpaRepository = orderJpaRepository;
    this.mapper = mapper;
  }

  // --- Write Side: OrderRepository ---

  @Override
  public Order save(Order order) {
    OrderJpaEntity entity = mapper.toJpaEntity(order);
    OrderJpaEntity savedEntity = orderJpaRepository.save(entity);
    return mapper.toDomain(savedEntity);
  }

  @Override
  public Optional<Order> findById(String id) {
    return orderJpaRepository.findById(id).map(mapper::toDomain);
  }

  @Override
  public void delete(Order order) {
    orderJpaRepository.deleteById(order.getId());
  }

  // --- Read Side: OrderQueryPort ---

  @Override
  public Optional<OrderResponse> getOrderById(String id) {
    return orderJpaRepository.findById(id).map(this::toResponseDto);
  }

  @Override
  public PagedResult<OrderResponse> findAll(int page, int size) {
    Page<OrderJpaEntity> entityPage = orderJpaRepository.findAll(PageRequest.of(page, size));
    List<OrderResponse> content =
        entityPage.getContent().stream().map(this::toResponseDto).collect(Collectors.toList());

    return new PagedResult<>(
        content,
        entityPage.getNumber(),
        entityPage.getSize(),
        entityPage.getTotalElements(),
        entityPage.getTotalPages());
  }

  private OrderResponse toResponseDto(OrderJpaEntity entity) {
    List<OrderItemResponse> itemResponses =
        entity.getItems().stream()
            .map(
                item ->
                    new OrderItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getPrice()))
            .collect(Collectors.toList());

    return new OrderResponse(
        entity.getId(),
        entity.getCustomerId(),
        itemResponses,
        entity.getTotalAmount(),
        entity.getStatus(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }
}
