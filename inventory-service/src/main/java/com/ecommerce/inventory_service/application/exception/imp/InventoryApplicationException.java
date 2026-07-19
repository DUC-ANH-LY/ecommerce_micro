package com.ecommerce.inventory_service.application.exception.imp;

import com.ecommerce.inventory_service.exception.AppException;
import com.ecommerce.inventory_service.exception.ErrorCode;

public class InventoryApplicationException extends AppException {
  public InventoryApplicationException(ErrorCode errorCode) {
    super(errorCode);
  }
}
