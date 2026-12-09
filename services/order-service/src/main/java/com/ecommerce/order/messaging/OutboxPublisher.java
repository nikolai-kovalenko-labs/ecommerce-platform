package com.ecommerce.order.messaging;

import com.ecommerce.order.domain.OutboxEvent;
import com.ecommerce.order.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/**
 * Transactional-outbox relay. Guarantees "the order is saved <=> its event is eventually published"
 * (at-least-once; consumers are idempotent). Runs on a single instance here; with several replicas use
 * "SELECT ... FOR UPDATE SKIP LOCKED" or Debezium CDC instead of polling.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, Object> kafka;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelayString = "${outbox.poll-interval-ms:1000}")
    @Transactional
    public void publishPending() {
        for (OutboxEvent event : outbox.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                Object payload = objectMapper.readValue(event.getPayload(), Class.forName(event.getEventType()));
                kafka.send(event.getTopic(), event.getEventKey(), payload).get(5, TimeUnit.SECONDS);
                event.markPublished();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                // Stop at the first failure to preserve ordering; the rest is retried on the next tick
                log.warn("Outbox publish to {} failed, will retry: {}", event.getTopic(), e.getMessage());
                return;
            }
        }
    }
}
