package com.ecommerce.inventory_service.infrastructure.messaging;

import com.ecommerce.common.outbox.OutboxStatus;
import com.ecommerce.inventory_service.infrastructure.persistence.OutboxMessageJpaEntity;
import com.ecommerce.inventory_service.infrastructure.persistence.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@ConditionalOnProperty(name = "outbox.relay.polling.enabled", havingValue = "true", matchIfMissing = true)
public class InventoryServiceOutboxRelayScheduler {

  private final OutboxRepository outboxRepository;
  private final KafkaTemplate<String, Object> kafkaTemplate;
  private final ObjectMapper objectMapper;
  private final Counter failedMessagesCounter;

  public InventoryServiceOutboxRelayScheduler(
      OutboxRepository outboxRepository,
      KafkaTemplate<String, Object> kafkaTemplate,
      ObjectMapper objectMapper,
      MeterRegistry meterRegistry) {
    this.outboxRepository = outboxRepository;
    this.kafkaTemplate = kafkaTemplate;
    this.objectMapper = objectMapper;
    this.failedMessagesCounter =
        meterRegistry.counter("outbox_failed_messages_total", "service", "inventory-service");

    Gauge.builder(
            "outbox_pending_messages_count",
            outboxRepository,
            repo -> repo.countByStatus(OutboxStatus.PENDING))
        .tag("service", "inventory-service")
        .register(meterRegistry);
  }

  @Scheduled(fixedDelayString = "${outbox.relay.interval-ms:2000}")
  @Transactional
  public void relayPendingMessages() {
    List<OutboxMessageJpaEntity> pendingMessages = outboxRepository.findPendingMessagesForUpdate();

    for (OutboxMessageJpaEntity message : pendingMessages) {
      try {
        message.setStatus(OutboxStatus.PROCESSING);
        outboxRepository.saveAndFlush(message);

        Class<?> clazz = Class.forName(message.getEventType());
        Object payloadObject = objectMapper.readValue(message.getPayload(), clazz);

        kafkaTemplate
            .send(message.getTopic(), message.getAggregateId(), payloadObject)
            .get(5, TimeUnit.SECONDS);

        message.setStatus(OutboxStatus.PUBLISHED);
        message.setProcessedAt(LocalDateTime.now());
        outboxRepository.save(message);
        log.debug("Successfully relayed outbox message ID: {}", message.getId());
      } catch (Exception e) {
        log.error("Failed to relay outbox message ID: {}", message.getId(), e);
        message.setStatus(OutboxStatus.FAILED);
        message.setRetryCount(message.getRetryCount() + 1);
        message.setErrorMessage(e.getMessage());
        outboxRepository.save(message);
        failedMessagesCounter.increment();
      }
    }
  }
}
