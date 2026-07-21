package com.ecommerce.product_service.application.port.dtos;

import java.util.List;
import java.util.Map;

public record SearchResult(
    List<String> productIds, List<String> categoryIds, Map<String, Float> scoreMap) {}
