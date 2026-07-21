package com.ecommerce.inventory_service.application.query.imp;

import com.ecommerce.inventory_service.application.query.dtos.GetStockQuery;
import com.ecommerce.inventory_service.application.query.dtos.InventoryResponse;
import com.ecommerce.inventory_service.application.query.interfaces.InventoryQueryPort;
import com.ecommerce.inventory_service.application.query.interfaces.QueryHandler;

public class GetStockQueryHandler implements QueryHandler<GetStockQuery, InventoryResponse> {

  private final InventoryQueryPort inventoryQueryPort;

  public GetStockQueryHandler(InventoryQueryPort inventoryQueryPort) {
    this.inventoryQueryPort = inventoryQueryPort;
  }

  @Override
  public InventoryResponse handle(GetStockQuery query) {
    return inventoryQueryPort.getStock(query.productId());
  }
}
