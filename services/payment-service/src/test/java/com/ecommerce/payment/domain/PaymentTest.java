package com.ecommerce.payment.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentTest {

    private Payment payment() {
        return Payment.initiate(UUID.randomUUID(), UUID.randomUUID(), "a@b.com", new BigDecimal("10.00"));
    }

    @Test
    void completedPaymentCanBeRefundedOnce() {
        Payment p = payment();
        p.complete("ref");
        p.refund();
        assertEquals(PaymentStatus.REFUNDED, p.getStatus());
        assertThrows(IllegalStateException.class, p::refund);
    }

    @Test
    void failedPaymentCannotBeCompleted() {
        Payment p = payment();
        p.fail("declined");
        assertThrows(IllegalStateException.class, () -> p.complete("ref"));
    }

    @Test
    void initiatedPaymentCannotBeRefunded() {
        assertThrows(IllegalStateException.class, () -> payment().refund());
    }
}
