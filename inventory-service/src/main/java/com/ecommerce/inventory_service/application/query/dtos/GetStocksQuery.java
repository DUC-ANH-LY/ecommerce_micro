package com.ecommerce.inventory_service.application.query.dtos;

import java.util.List;

public record GetStocksQuery(List<String> productIds) {}
