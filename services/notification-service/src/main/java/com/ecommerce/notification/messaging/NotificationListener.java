package com.ecommerce.notification.messaging;

import com.ecommerce.common.events.OrderCancelledEvent;
import com.ecommerce.common.events.OrderConfirmedEvent;
import com.ecommerce.common.events.PaymentRefundedEvent;
import com.ecommerce.common.events.Topics;
import com.ecommerce.notification.email.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

/**
 * Non-blocking retries: a failing message moves to "<topic>-retry-N" topics with exponential backoff
 * (1s, 2s, 4s) so it never blocks the main topic; after the last attempt it lands on "<topic>-dlt".
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationListener {

    private final EmailService email;

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0))
    @KafkaListener(topics = {Topics.ORDER_CONFIRMED, Topics.ORDER_CANCELLED, Topics.PAYMENT_REFUNDED},
            groupId = "notification-service")
    public void onEvent(ConsumerRecord<String, Object> record) {
        Object event = record.value();
        switch (event) {
            case OrderConfirmedEvent e -> email.send(e.userEmail(), "Your order is confirmed",
                    "Thank you! Order " + e.orderId() + " for " + e.totalAmount() + " has been paid and confirmed.");
            case OrderCancelledEvent e -> email.send(e.userEmail(), "Your order was cancelled",
                    "Order " + e.orderId() + " was cancelled. Reason: " + e.reason());
            case PaymentRefundedEvent e -> email.send(e.userEmail(), "Your refund was processed",
                    "We refunded " + e.amount() + " for order " + e.orderId() + ".");
            default -> log.warn("Ignoring unexpected event type {}", event == null ? null : event.getClass().getName());
        }
    }

    /** Last stop for messages that failed every retry: alert / persist for manual replay in a real system. */
    @DltHandler
    public void onDeadLetter(ConsumerRecord<String, Object> record) {
        log.error("DEAD LETTER on {}: {}", record.topic(), record.value());
    }
}
