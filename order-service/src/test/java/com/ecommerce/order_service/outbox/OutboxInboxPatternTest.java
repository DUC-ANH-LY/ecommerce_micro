package com.ecommerce.order_service.outbox;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.ecommerce.common.outbox.OutboxStatus;
import com.ecommerce.common.reply.InventoryReplyEvent;
import com.ecommerce.order_service.application.port.dtos.InventoryItemInfo;
import com.ecommerce.order_service.application.saga.imp.OrderCreateSagaOrchestrator;
import com.ecommerce.order_service.infrastructure.messaging.KafkaCommandProducer;
import com.ecommerce.order_service.infrastructure.messaging.KafkaSagaReplyConsumer;
import com.ecommerce.order_service.infrastructure.messaging.OrderServiceOutboxRelayScheduler;
import com.ecommerce.order_service.infrastructure.persistence.InboxMessageJpaEntity;
import com.ecommerce.order_service.infrastructure.persistence.InboxRepository;
import com.ecommerce.order_service.infrastructure.persistence.OutboxMessageJpaEntity;
import com.ecommerce.order_service.infrastructure.persistence.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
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
class OutboxInboxPatternTest {

  @Mock private OutboxRepository outboxRepository;
  @Mock private InboxRepository inboxRepository;
  @Mock private KafkaTemplate<String, Object> kafkaTemplate;
  @Mock private OrderCreateSagaOrchestrator sagaOrchestrator;
  @Mock private MeterRegistry meterRegistry;
  @Mock private Counter counter;

  private ObjectMapper objectMapper = new ObjectMapper();
  private KafkaCommandProducer commandProducer;
  private KafkaSagaReplyConsumer replyConsumer;
  private OrderServiceOutboxRelayScheduler relayScheduler;

  @BeforeEach
  void setUp() {
    lenient()
        .when(meterRegistry.counter(anyString(), anyString(), anyString()))
        .thenReturn(counter);
    objectMapper.findAndRegisterModules();
    commandProducer = new KafkaCommandProducer(outboxRepository, objectMapper);
    replyConsumer = new KafkaSagaReplyConsumer(sagaOrchestrator, inboxRepository);
    relayScheduler =
        new OrderServiceOutboxRelayScheduler(
            outboxRepository, kafkaTemplate, objectMapper, meterRegistry);
  }

  @Test
  void testDualWritePrevention_savedToOutboxNotKafka() {
    String orderId = "ORD-1001";
    List<InventoryItemInfo> items = List.of(new InventoryItemInfo("PROD-1", 2));

    commandProducer.sendCheckInventoryCommand(orderId, items);

    ArgumentCaptor<OutboxMessageJpaEntity> captor =
        ArgumentCaptor.forClass(OutboxMessageJpaEntity.class);
    verify(outboxRepository, times(1)).save(captor.capture());
    verifyNoInteractions(kafkaTemplate);

    OutboxMessageJpaEntity saved = captor.getValue();
    assertEquals("ORDER", saved.getAggregateType());
    assertEquals(orderId, saved.getAggregateId());
    assertEquals("inventory-check-commands-topic", saved.getTopic());
    assertEquals(OutboxStatus.PENDING, saved.getStatus());
    assertNotNull(saved.getPayload());
  }

  @Test
  void testInboxDuplicateRejection() {
    String messageId = UUID.randomUUID().toString();
    InventoryReplyEvent event =
        new InventoryReplyEvent(messageId, LocalDateTime.now(), "ORD-1001", "SUCCESS", "OK", "CHECK");

    when(inboxRepository.existsById(messageId)).thenReturn(false);
    replyConsumer.consumeInventoryReplyEvent(event);
    verify(sagaOrchestrator, times(1)).handleInventoryReply("ORD-1001", "CHECK", "SUCCESS", "OK");
    verify(inboxRepository, times(1)).save(any(InboxMessageJpaEntity.class));

    reset(sagaOrchestrator, inboxRepository);
    when(inboxRepository.existsById(messageId)).thenReturn(true);
    replyConsumer.consumeInventoryReplyEvent(event);
    verifyNoInteractions(sagaOrchestrator);
    verify(inboxRepository, never()).save(any());
  }

  @Test
  void testOutboxRelayScheduler_concurrencyLockingAndPublishing() throws Exception {
    OutboxMessageJpaEntity message =
        OutboxMessageJpaEntity.builder()
            .id(UUID.randomUUID().toString())
            .aggregateType("ORDER")
            .aggregateId("ORD-1001")
            .eventType("com.ecommerce.common.command.CheckInventoryCommand")
            .topic("inventory-check-commands-topic")
            .payload("{\"orderId\":\"ORD-1001\",\"items\":[]}")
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
        .send(eq("inventory-check-commands-topic"), eq("ORD-1001"), any());
    assertEquals(OutboxStatus.PUBLISHED, message.getStatus());
    assertNotNull(message.getProcessedAt());
  }
}
