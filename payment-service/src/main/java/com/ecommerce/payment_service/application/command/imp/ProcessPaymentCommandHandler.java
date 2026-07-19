package com.ecommerce.payment_service.application.command.imp;

import com.ecommerce.payment_service.application.command.dtos.ProcessPaymentCommand;
import com.ecommerce.payment_service.application.command.interfaces.CommandHandler;
import com.ecommerce.payment_service.application.exception.imp.PaymentApplicationException;
import com.ecommerce.payment_service.application.port.interfaces.PaymentRepository;
import com.ecommerce.payment_service.domain.model.Payment;
import com.ecommerce.payment_service.exception.ErrorCode;
import java.time.LocalDateTime;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ProcessPaymentCommandHandler implements CommandHandler<ProcessPaymentCommand, Void> {

  private final PaymentRepository paymentRepository;

  public ProcessPaymentCommandHandler(PaymentRepository paymentRepository) {
    this.paymentRepository = paymentRepository;
  }

  @Override
  public Void handle(ProcessPaymentCommand command) {
    log.info(
        "Processing payment of {} for order ID {} and customer ID {}",
        command.amount(),
        command.orderId(),
        command.customerId());

    try {
      Thread.sleep(500);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }

    if ("fail_payment".equals(command.customerId())) {
      log.error("Payment failed for customer: {}", command.customerId());
      Payment payment =
          Payment.builder()
              .orderId(command.orderId())
              .customerId(command.customerId())
              .amount(command.amount())
              .status("FAILED")
              .createdAt(LocalDateTime.now())
              .build();
      paymentRepository.save(payment);
      throw new PaymentApplicationException(ErrorCode.UNCATEGORIZED_EXCEPTION);
    }

    Payment payment =
        Payment.builder()
            .orderId(command.orderId())
            .customerId(command.customerId())
            .amount(command.amount())
            .status("SUCCESS")
            .createdAt(LocalDateTime.now())
            .build();
    paymentRepository.save(payment);

    log.info("Payment successful of {} for order ID {}", command.amount(), command.orderId());
    return null;
  }
}
