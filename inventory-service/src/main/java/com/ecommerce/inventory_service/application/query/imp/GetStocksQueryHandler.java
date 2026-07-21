package com.ecommerce.inventory_service.application.query.imp;

import com.ecommerce.inventory_service.application.query.dtos.GetStocksQuery;
import com.ecommerce.inventory_service.application.query.dtos.InventoryResponse;
import com.ecommerce.inventory_service.application.query.interfaces.InventoryQueryPort;
import com.ecommerce.inventory_service.application.query.interfaces.QueryHandler;
import java.util.List;

public class GetStocksQueryHandler
    implements QueryHandler<GetStocksQuery, List<InventoryResponse>> {

  private final InventoryQueryPort inventoryQueryPort;

  public GetStocksQueryHandler(InventoryQueryPort inventoryQueryPort) {
    this.inventoryQueryPort = inventoryQueryPort;
  }

  @Override
  public List<InventoryResponse> handle(GetStocksQuery query) {
    return inventoryQueryPort.getStocks(query.productIds());
  }
}
