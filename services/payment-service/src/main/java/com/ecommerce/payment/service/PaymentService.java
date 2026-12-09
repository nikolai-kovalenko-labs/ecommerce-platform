package com.ecommerce.payment.service;

import com.ecommerce.common.events.InventoryReservedEvent;
import com.ecommerce.common.events.PaymentRefundedEvent;
import com.ecommerce.common.events.Topics;
import com.ecommerce.common.kafka.EventPublisher;
import com.ecommerce.common.security.AuthenticatedUser;
import com.ecommerce.common.web.ApiException;
import com.ecommerce.payment.domain.Payment;
import com.ecommerce.payment.domain.PaymentStatus;
import com.ecommerce.payment.gateway.ChargeResult;
import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final EventPublisher events;
    private final TransactionTemplate tx;

    /**
     * Payment initiation, driven by the saga (inventory.reserved).
     * Three short steps; the slow external call is deliberately NOT inside a DB transaction:
     *   1. record INITIATED (idempotent per order)   2. charge the provider   3. record the outcome
     */
    public Payment process(InventoryReservedEvent event) {
        Payment payment = findOrInitiate(event);
        if (payment.getStatus() != PaymentStatus.INITIATED) {
            return payment; // redelivered event: outcome already recorded
        }

        ChargeResult result;
        try {
            result = gateway.charge(event.orderId(), event.totalAmount());
        } catch (Exception e) {
            // retries exhausted / circuit open -> treat as a failed payment so the saga can compensate
            log.warn("Gateway unavailable for order {}: {}", event.orderId(), e.getMessage());
            result = ChargeResult.declined("Payment provider unavailable, please try again later");
        }

        ChargeResult finalResult = result;
        return tx.execute(status -> {
            Payment fresh = payments.findById(payment.getId()).orElseThrow();
            if (finalResult.success()) {
                fresh.complete(finalResult.reference());
            } else {
                fresh.fail(finalResult.failureReason());
            }
            return fresh;
        });
    }

    /** Refund workflow: COMPLETED -> provider refund -> REFUNDED -> payment.refunded event. Safe to call twice. */
    public Payment refund(UUID orderId, AuthenticatedUser caller) {
        Payment payment = getForCaller(orderId, caller);

        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            try {
                gateway.refund(payment.getProviderReference());
            } catch (Exception e) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "Refund could not be processed by the payment provider, please retry");
            }
            UUID paymentId = payment.getId();
            payment = tx.execute(status -> {
                Payment fresh = payments.findById(paymentId).orElseThrow();
                fresh.refund();
                return fresh;
            });
        } else if (payment.getStatus() != PaymentStatus.REFUNDED) {
            throw ApiException.conflict("Only completed payments can be refunded (status: " + payment.getStatus() + ")");
        }

        // Also reached on a repeated call: re-publishing heals a lost event; consumers are idempotent
        events.publish(Topics.PAYMENT_REFUNDED, orderId.toString(),
                new PaymentRefundedEvent(orderId, payment.getUserEmail(), payment.getAmount()));
        return payment;
    }

    @Transactional(readOnly = true)
    public Payment getForCaller(UUID orderId, AuthenticatedUser caller) {
        Payment payment = payments.findByOrderId(orderId)
                .orElseThrow(() -> ApiException.notFound("No payment for order " + orderId));
        if (!payment.getUserId().equals(caller.id()) && !caller.isAdmin()) {
            throw ApiException.notFound("No payment for order " + orderId);
        }
        return payment;
    }

    private Payment findOrInitiate(InventoryReservedEvent event) {
        return payments.findByOrderId(event.orderId()).orElseGet(() -> {
            try {
                return tx.execute(status -> payments.save(
                        Payment.initiate(event.orderId(), event.userId(), event.userEmail(), event.totalAmount())));
            } catch (DataIntegrityViolationException race) {
                // two deliveries raced; the UNIQUE(order_id) constraint picked the winner
                return payments.findByOrderId(event.orderId()).orElseThrow();
            }
        });
    }
}
