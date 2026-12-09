package com.ecommerce.order.messaging;

import com.ecommerce.common.events.InventoryRejectedEvent;
import com.ecommerce.common.events.PaymentCompletedEvent;
import com.ecommerce.common.events.PaymentFailedEvent;
import com.ecommerce.common.events.PaymentRefundedEvent;
import com.ecommerce.common.events.Topics;
import com.ecommerce.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Order Service's side of the saga: reacts to inventory and payment outcomes. */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventListener {

    private static final String GROUP = "order-service";
    private final OrderService orders;

    @KafkaListener(topics = Topics.INVENTORY_REJECTED, groupId = GROUP)
    public void onInventoryRejected(InventoryRejectedEvent event) {
        log.info("inventory.rejected for order {}: {}", event.orderId(), event.reason());
        orders.onInventoryRejected(event.orderId(), event.reason());
    }

    @KafkaListener(topics = Topics.PAYMENT_COMPLETED, groupId = GROUP)
    public void onPaymentCompleted(PaymentCompletedEvent event) {
        log.info("payment.completed for order {}", event.orderId());
        orders.onPaymentCompleted(event.orderId());
    }

    @KafkaListener(topics = Topics.PAYMENT_FAILED, groupId = GROUP)
    public void onPaymentFailed(PaymentFailedEvent event) {
        log.info("payment.failed for order {}: {}", event.orderId(), event.reason());
        orders.onPaymentFailed(event.orderId(), event.reason());
    }

    @KafkaListener(topics = Topics.PAYMENT_REFUNDED, groupId = GROUP)
    public void onPaymentRefunded(PaymentRefundedEvent event) {
        log.info("payment.refunded for order {}", event.orderId());
        orders.onPaymentRefunded(event.orderId());
    }
}
