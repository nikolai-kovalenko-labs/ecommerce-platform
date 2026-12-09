package com.ecommerce.inventory.messaging;

import com.ecommerce.common.events.InventoryRejectedEvent;
import com.ecommerce.common.events.InventoryReservedEvent;
import com.ecommerce.common.events.OrderCancelledEvent;
import com.ecommerce.common.events.OrderCreatedEvent;
import com.ecommerce.common.events.PaymentCompletedEvent;
import com.ecommerce.common.events.PaymentRefundedEvent;
import com.ecommerce.common.events.Topics;
import com.ecommerce.common.kafka.EventPublisher;
import com.ecommerce.inventory.service.InventoryService;
import com.ecommerce.inventory.service.ReservationOutcome;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Pattern: consume -> idempotent DB transaction -> publish -> commit offset.
 * If publishing fails the offset is not committed, the record is redelivered, and the idempotent
 * service call is a no-op the second time, so the event is eventually published exactly once logically.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryEventListener {

    private static final String GROUP = "inventory-service";

    private final InventoryService inventory;
    private final EventPublisher events;

    @KafkaListener(topics = Topics.ORDER_CREATED, groupId = GROUP)
    public void onOrderCreated(OrderCreatedEvent order) {
        ReservationOutcome outcome = inventory.reserve(order);
        if (outcome.success()) {
            log.info("Stock reserved for order {}", order.orderId());
            events.publish(Topics.INVENTORY_RESERVED, order.orderId().toString(),
                    new InventoryReservedEvent(order.orderId(), order.userId(), order.userEmail(), order.totalAmount()));
        } else {
            log.info("Stock rejected for order {}: {}", order.orderId(), outcome.reason());
            events.publish(Topics.INVENTORY_REJECTED, order.orderId().toString(),
                    new InventoryRejectedEvent(order.orderId(), outcome.reason()));
        }
    }

    @KafkaListener(topics = Topics.PAYMENT_COMPLETED, groupId = GROUP)
    public void onPaymentCompleted(PaymentCompletedEvent event) {
        inventory.commit(event.orderId());
    }

    @KafkaListener(topics = Topics.ORDER_CANCELLED, groupId = GROUP)
    public void onOrderCancelled(OrderCancelledEvent event) {
        inventory.release(event.orderId());
    }

    @KafkaListener(topics = Topics.PAYMENT_REFUNDED, groupId = GROUP)
    public void onPaymentRefunded(PaymentRefundedEvent event) {
        inventory.restock(event.orderId());
    }
}
