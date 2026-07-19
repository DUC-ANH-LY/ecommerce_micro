package com.ecommerce.inventory_service.application.command.dtos;

import com.ecommerce.common.dto.InventoryItemRequest;
import java.util.List;

public record RefundInventoryCommand(List<InventoryItemRequest> items) {}
