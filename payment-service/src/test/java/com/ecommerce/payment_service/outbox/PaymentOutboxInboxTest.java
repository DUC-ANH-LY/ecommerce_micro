package com.ecommerce.payment_service.outbox;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.ecommerce.common.command.ProcessPaymentCommand;
import com.ecommerce.common.outbox.OutboxStatus;
import com.ecommerce.payment_service.application.command.interfaces.CommandHandler;
import com.ecommerce.payment_service.infrastructure.messaging.KafkaPaymentCommandConsumer;
import com.ecommerce.payment_service.infrastructure.messaging.PaymentServiceOutboxRelayScheduler;
import com.ecommerce.payment_service.infrastructure.persistence.InboxMessageJpaEntity;
import com.ecommerce.payment_service.infrastructure.persistence.InboxRepository;
import com.ecommerce.payment_service.infrastructure.persistence.OutboxMessageJpaEntity;
import com.ecommerce.payment_service.infrastructure.persistence.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

@ExtendWith(MockitoExtension.class)
class PaymentOutboxInboxTest {

  @Mock private CommandHandler<com.ecommerce.payment_service.application.command.dtos.ProcessPaymentCommand, Void> processHandler;
  @Mock private OutboxRepository outboxRepository;
  @Mock private InboxRepository inboxRepository;
  @Mock private KafkaTemplate<String, Object> kafkaTemplate;
  @Mock private MeterRegistry meterRegistry;
  @Mock private Counter counter;

  private ObjectMapper objectMapper = new ObjectMapper();
  private KafkaPaymentCommandConsumer consumer;
  private PaymentServiceOutboxRelayScheduler relayScheduler;

  @BeforeEach
  void setUp() {
    lenient()
        .when(meterRegistry.counter(anyString(), anyString(), anyString()))
        .thenReturn(counter);
    objectMapper.findAndRegisterModules();
    consumer =
        new KafkaPaymentCommandConsumer(
            processHandler, outboxRepository, inboxRepository, objectMapper);
    relayScheduler =
        new PaymentServiceOutboxRelayScheduler(
            outboxRepository, kafkaTemplate, objectMapper, meterRegistry);
  }

  @Test
  void testProcessPaymentCommand_savedToInboxAndOutbox() {
    String messageId = UUID.randomUUID().toString();
    ProcessPaymentCommand command =
        new ProcessPaymentCommand(messageId, LocalDateTime.now(), "ORD-3001", "CUST-1", BigDecimal.valueOf(100));

    when(inboxRepository.existsById(messageId)).thenReturn(false);
    consumer.consumeProcessPaymentCommand(command);

    verify(processHandler, times(1)).handle(any());
    verify(inboxRepository, times(1)).save(any(InboxMessageJpaEntity.class));
    verify(outboxRepository, times(1)).save(any(OutboxMessageJpaEntity.class));
  }

  @Test
  void testDuplicateProcessPaymentCommand_rejectedByInbox() {
    String messageId = UUID.randomUUID().toString();
    ProcessPaymentCommand command =
        new ProcessPaymentCommand(messageId, LocalDateTime.now(), "ORD-3001", "CUST-1", BigDecimal.valueOf(100));

    when(inboxRepository.existsById(messageId)).thenReturn(true);
    consumer.consumeProcessPaymentCommand(command);

    verifyNoInteractions(processHandler);
    verify(inboxRepository, never()).save(any());
    verify(outboxRepository, never()).save(any());
  }

  @Test
  void testPaymentOutboxRelayScheduler() throws Exception {
    OutboxMessageJpaEntity message =
        OutboxMessageJpaEntity.builder()
            .id(UUID.randomUUID().toString())
            .aggregateType("PAYMENT")
            .aggregateId("ORD-3001")
            .eventType("com.ecommerce.common.reply.PaymentReplyEvent")
            .topic("payment-replies-topic")
            .payload("{\"orderId\":\"ORD-3001\",\"status\":\"SUCCESS\",\"message\":\"OK\"}")
            .status(OutboxStatus.PENDING)
            .createdAt(LocalDateTime.now())
            .build();

    when(outboxRepository.findPendingMessagesForUpdate())
        .thenReturn(Collections.singletonList(message));

    CompletableFuture<SendResult<String, Object>> future =
        CompletableFuture.completedFuture(mock(SendResult.class));
    when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

    relayScheduler.relayPendingMessages();

    verify(outboxRepository, times(1)).findPendingMessagesForUpdate();
    verify(kafkaTemplate, times(1))
        .send(eq("payment-replies-topic"), eq("ORD-3001"), any());
    assertEquals(OutboxStatus.PUBLISHED, message.getStatus());
    assertNotNull(message.getProcessedAt());
  }
}
