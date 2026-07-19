package com.ecommerce.order_service.application.query.dtos;

import java.util.List;

public record PagedResult<T>(
    List<T> content, int pageNumber, int pageSize, long totalElements, int totalPages) {}
