package com.ecommerce.payment_service.application.exception.imp;

import com.ecommerce.payment_service.exception.AppException;
import com.ecommerce.payment_service.exception.ErrorCode;

public class PaymentApplicationException extends AppException {
  public PaymentApplicationException(ErrorCode errorCode) {
    super(errorCode);
  }
}
