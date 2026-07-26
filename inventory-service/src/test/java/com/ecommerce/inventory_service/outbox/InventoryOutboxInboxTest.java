package com.ecommerce.inventory_service.outbox;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.ecommerce.common.command.CheckInventoryCommand;
import com.ecommerce.common.dto.InventoryItemRequest;
import com.ecommerce.common.outbox.OutboxStatus;
import com.ecommerce.inventory_service.application.command.interfaces.CommandHandler;
import com.ecommerce.inventory_service.infrastructure.messaging.InventoryServiceOutboxRelayScheduler;
import com.ecommerce.inventory_service.infrastructure.messaging.KafkaInventoryCommandConsumer;
import com.ecommerce.inventory_service.infrastructure.persistence.InboxMessageJpaEntity;
import com.ecommerce.inventory_service.infrastructure.persistence.InboxRepository;
import com.ecommerce.inventory_service.infrastructure.persistence.OutboxMessageJpaEntity;
import com.ecommerce.inventory_service.infrastructure.persistence.OutboxRepository;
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
class InventoryOutboxInboxTest {

  @Mock private CommandHandler<com.ecommerce.inventory_service.application.command.dtos.CheckInventoryCommand, Void> checkHandler;
  @Mock private CommandHandler<com.ecommerce.inventory_service.application.command.dtos.DeductInventoryCommand, Void> deductHandler;
  @Mock private CommandHandler<com.ecommerce.inventory_service.application.command.dtos.RefundInventoryCommand, Void> refundHandler;
  @Mock private OutboxRepository outboxRepository;
  @Mock private InboxRepository inboxRepository;
  @Mock private KafkaTemplate<String, Object> kafkaTemplate;
  @Mock private MeterRegistry meterRegistry;
  @Mock private Counter counter;

  private ObjectMapper objectMapper = new ObjectMapper();
  private KafkaInventoryCommandConsumer consumer;
  private InventoryServiceOutboxRelayScheduler relayScheduler;

  @BeforeEach
  void setUp() {
    lenient()
        .when(meterRegistry.counter(anyString(), anyString(), anyString()))
        .thenReturn(counter);
    objectMapper.findAndRegisterModules();
    consumer =
        new KafkaInventoryCommandConsumer(
            checkHandler, deductHandler, refundHandler, outboxRepository, inboxRepository, objectMapper);
    relayScheduler =
        new InventoryServiceOutboxRelayScheduler(
            outboxRepository, kafkaTemplate, objectMapper, meterRegistry);
  }

  @Test
  void testCheckInventoryCommand_savedToInboxAndOutbox() {
    String messageId = UUID.randomUUID().toString();
    CheckInventoryCommand command =
        new CheckInventoryCommand(messageId, LocalDateTime.now(), "ORD-2001", List.of(new InventoryItemRequest("PROD-1", 1)));

    when(inboxRepository.existsById(messageId)).thenReturn(false);
    consumer.consumeCheckInventoryCommand(command);

    verify(checkHandler, times(1)).handle(any());
    verify(inboxRepository, times(1)).save(any(InboxMessageJpaEntity.class));
    verify(outboxRepository, times(1)).save(any(OutboxMessageJpaEntity.class));
  }

  @Test
  void testDuplicateCheckInventoryCommand_rejectedByInbox() {
    String messageId = UUID.randomUUID().toString();
    CheckInventoryCommand command =
        new CheckInventoryCommand(messageId, LocalDateTime.now(), "ORD-2001", List.of());

    when(inboxRepository.existsById(messageId)).thenReturn(true);
    consumer.consumeCheckInventoryCommand(command);

    verifyNoInteractions(checkHandler);
    verify(inboxRepository, never()).save(any());
    verify(outboxRepository, never()).save(any());
  }

  @Test
  void testInventoryOutboxRelayScheduler() throws Exception {
    OutboxMessageJpaEntity message =
        OutboxMessageJpaEntity.builder()
            .id(UUID.randomUUID().toString())
            .aggregateType("INVENTORY")
            .aggregateId("ORD-2001")
            .eventType("com.ecommerce.common.reply.InventoryReplyEvent")
            .topic("inventory-replies-topic")
            .payload("{\"orderId\":\"ORD-2001\",\"status\":\"SUCCESS\",\"message\":\"OK\",\"step\":\"CHECK\"}")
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
        .send(eq("inventory-replies-topic"), eq("ORD-2001"), any());
    assertEquals(OutboxStatus.PUBLISHED, message.getStatus());
    assertNotNull(message.getProcessedAt());
  }
}
