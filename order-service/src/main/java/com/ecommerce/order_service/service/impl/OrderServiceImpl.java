package com.ecommerce.order_service.service.impl;

import com.ecommerce.order_service.dto.request.OrderItemRequest;
import com.ecommerce.order_service.dto.request.OrderRequest;
import com.ecommerce.order_service.dto.request.ProductRequest;
import com.ecommerce.order_service.dto.response.ApiResponse;
import com.ecommerce.order_service.dto.response.ProductResponse;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderItem;
import com.ecommerce.order_service.entity.OrderStatus;
import com.ecommerce.order_service.exception.AppException;
import com.ecommerce.order_service.exception.ErrorCode;
import com.ecommerce.order_service.repository.OrderRepository;
import com.ecommerce.order_service.service.OrderService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

  private final OrderRepository orderRepository;
  private final RestClient productServiceRestClient;

  @Override
  public Order createOrder(OrderRequest request) {
    log.info("Creating order for customer: {}", request.getCustomerId());

    List<OrderItem> orderItems = new ArrayList<>();
    BigDecimal totalAmount = BigDecimal.ZERO;

    for (OrderItemRequest itemRequest : request.getItems()) {
      ProductResponse product = fetchProduct(itemRequest.getProductId());

      if (product.getStock() < itemRequest.getQuantity()) {
        log.error(
            "Insufficient stock for product: {}. Available: {}, Requested: {}",
            product.getName(),
            product.getStock(),
            itemRequest.getQuantity());
        throw new AppException(ErrorCode.INSUFFICIENT_STOCK);
      }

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

      // Deduct stock in product-service
      deductProductStock(product, itemRequest.getQuantity());
    }

    Order order =
        Order.builder()
            .customerId(request.getCustomerId())
            .totalAmount(totalAmount)
            .status(OrderStatus.COMPLETED)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

    for (OrderItem item : orderItems) {
      item.setOrder(order);
    }
    order.setItems(orderItems);

    return orderRepository.save(order);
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

  private void deductProductStock(ProductResponse product, int quantityToDeduct) {
    int newStock = product.getStock() - quantityToDeduct;
    Set<String> categoryIds = null;
    if (product.getCategories() != null) {
      categoryIds =
          product.getCategories().stream()
              .map(ProductResponse.CategoryResponse::getId)
              .collect(Collectors.toSet());
    }

    ProductRequest updateRequest =
        ProductRequest.builder()
            .name(product.getName())
            .description(product.getDescription())
            .price(product.getPrice())
            .stock(newStock)
            .categoryIds(categoryIds)
            .build();

    try {
      productServiceRestClient
          .put()
          .uri("/api/products/{id}", product.getId())
          .body(updateRequest)
          .retrieve()
          .toBodilessEntity();
      log.info("Successfully updated product {} stock to {}", product.getName(), newStock);
    } catch (Exception e) {
      log.error("Error updating product stock for product id: {}", product.getId(), e);
      throw new AppException(ErrorCode.PRODUCT_SERVICE_ERROR);
    }
  }
}
