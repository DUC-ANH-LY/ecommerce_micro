package com.ecommerce.order_service.service.impl;

import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.common.event.OrderCreatedEvent;
import com.ecommerce.order_service.dto.request.OrderItemRequest;
import com.ecommerce.order_service.dto.request.OrderRequest;
import com.ecommerce.order_service.dto.response.ApiResponse;
import com.ecommerce.order_service.dto.response.ProductResponse;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderItem;
import com.ecommerce.order_service.entity.OrderStatus;
import com.ecommerce.order_service.exception.AppException;
import com.ecommerce.order_service.exception.ErrorCode;
import com.ecommerce.order_service.repository.OrderRepository;
import com.ecommerce.order_service.service.OrderService;
import com.ecommerce.order_service.service.PaymentService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

  private final OrderRepository orderRepository;
  private final RestClient productServiceRestClient;
  private final RestClient inventoryServiceRestClient;
  private final PaymentService paymentService;
  private final KafkaTemplate<String, Object> kafkaTemplate;

  @Override
  public Order createOrder(OrderRequest request) {
    log.info("Creating order for customer: {}", request.getCustomerId());

    // 1. Prepare inventory items for the saga
    List<InventoryItemRequest> inventoryItems =
        request.getItems().stream()
            .map(item -> new InventoryItemRequest(item.getProductId(), item.getQuantity()))
            .toList();

    List<OrderItem> orderItems = new ArrayList<>();
    BigDecimal totalAmount = BigDecimal.ZERO;

    // 2. Fetch product details and build order items
    for (OrderItemRequest itemRequest : request.getItems()) {
      ProductResponse product = fetchProduct(itemRequest.getProductId());

      BigDecimal price = product.getPrice();
      BigDecimal itemTotal = price.multiply(BigDecimal.valueOf(itemRequest.getQuantity()));
      totalAmount = totalAmount.add(itemTotal);

      orderItems.add(
          OrderItem.builder()
              .productId(product.getId())
              .productName(product.getName())
              .quantity(itemRequest.getQuantity())
              .price(price)
              .build());
    }

    // 3. Persist order as PENDING before handing off to Temporal
    Order order =
        Order.builder()
            .customerId(request.getCustomerId())
            .totalAmount(totalAmount)
            .status(OrderStatus.PENDING)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

    for (OrderItem item : orderItems) {
      item.setOrder(order);
    }
    order.setItems(orderItems);
    Order savedOrder = orderRepository.save(order);

    // 4. Process order asynchronously using Kafka Saga Orchestration
    try {
      OrderCreatedEvent orderEvent =
          OrderCreatedEvent.builder()
              .orderId(savedOrder.getId())
              .customerId(savedOrder.getCustomerId())
              .totalAmount(savedOrder.getTotalAmount())
              .items(inventoryItems)
              .build();

      kafkaTemplate.send("order-created-topic", orderEvent);
      log.info("OrderCreatedEvent sent to Kafka for orderId={}", savedOrder.getId());
    } catch (Exception e) {
      log.error(
          "Order process failed to start for order {}: {}", savedOrder.getId(), e.getMessage());
      savedOrder.setStatus(OrderStatus.CANCELLED);
      orderRepository.save(savedOrder);
      throw new AppException(ErrorCode.ORDER_CREATION_FAILED);
    }

    return savedOrder;
  }

  @Override
  public Order getOrderById(String id) {
    log.info("Fetching order by id: {}", id);
    return orderRepository
        .findById(id)
        .orElseThrow(
            () -> {
              log.error("Order not found with id: {}", id);
              return new AppException(ErrorCode.ORDER_NOT_FOUND);
            });
  }

  @Override
  public Page<Order> getOrders(int page, int size) {
    log.info("Fetching orders for page {} with size {}", page, size);
    return orderRepository.findAll(PageRequest.of(page, size));
  }

  @Override
  public Order updateOrderStatus(String id, OrderStatus status) {
    log.info("Updating order status for id: {} to {}", id, status);
    Order order = getOrderById(id);
    order.setStatus(status);
    order.setUpdatedAt(LocalDateTime.now());
    return orderRepository.save(order);
  }

  @Override
  public void deleteOrder(String id) {
    log.info("Deleting order with id: {}", id);
    Order order = getOrderById(id);
    orderRepository.delete(order);
  }

  private ProductResponse fetchProduct(String productId) {
    try {
      ApiResponse<ProductResponse> response =
          productServiceRestClient
              .get()
              .uri("/api/products/{id}", productId)
              .retrieve()
              .body(new ParameterizedTypeReference<ApiResponse<ProductResponse>>() {});

      if (response == null || response.getData() == null) {
        throw new AppException(ErrorCode.PRODUCT_NOT_FOUND);
      }
      return response.getData();
    } catch (Exception e) {
      log.error("Error calling product-service for product id: {}", productId, e);
      if (e instanceof AppException) {
        throw (AppException) e;
      }
      throw new AppException(ErrorCode.PRODUCT_SERVICE_ERROR);
    }
  }
}
