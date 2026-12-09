package com.ecommerce.common.kafka;

import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Synchronous publish: blocks until the broker acknowledges. Used inside Kafka listeners so that a failed
 * publish fails the listener, the offset is NOT committed and the message is redelivered (at-least-once).
 * Consumers are idempotent, so redelivery is safe.
 */
public class EventPublisher {

    private final KafkaTemplate<String, Object> template;

    public EventPublisher(KafkaTemplate<String, Object> template) {
        this.template = template;
    }

    public void publish(String topic, String key, Object event) {
        try {
            template.send(topic, key, event).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing to " + topic, e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Failed to publish to " + topic, e);
        }
    }
}
