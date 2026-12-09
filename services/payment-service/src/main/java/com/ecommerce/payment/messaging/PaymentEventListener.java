package com.ecommerce.payment.messaging;

import com.ecommerce.common.events.InventoryReservedEvent;
import com.ecommerce.common.events.PaymentCompletedEvent;
import com.ecommerce.common.events.PaymentFailedEvent;
import com.ecommerce.common.events.Topics;
import com.ecommerce.common.kafka.EventPublisher;
import com.ecommerce.payment.domain.Payment;
import com.ecommerce.payment.domain.PaymentStatus;
import com.ecommerce.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventListener {

    private final PaymentService payments;
    private final EventPublisher events;

    @KafkaListener(topics = Topics.INVENTORY_RESERVED, groupId = "payment-service")
    public void onInventoryReserved(InventoryReservedEvent event) {
        Payment payment = payments.process(event);
        String key = event.orderId().toString();

        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            log.info("Payment completed for order {}", event.orderId());
            events.publish(Topics.PAYMENT_COMPLETED, key,
                    new PaymentCompletedEvent(event.orderId(), payment.getId(), payment.getAmount()));
        } else if (payment.getStatus() == PaymentStatus.FAILED) {
            log.info("Payment failed for order {}: {}", event.orderId(), payment.getFailureReason());
            events.publish(Topics.PAYMENT_FAILED, key,
                    new PaymentFailedEvent(event.orderId(), payment.getFailureReason()));
        }
    }
}
