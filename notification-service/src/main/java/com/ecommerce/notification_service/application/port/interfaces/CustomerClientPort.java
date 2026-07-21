package com.ecommerce.notification_service.application.port.interfaces;

import com.ecommerce.notification_service.application.port.dtos.CustomerDto;

public interface CustomerClientPort {
  CustomerDto getCustomer(String customerId);
}
