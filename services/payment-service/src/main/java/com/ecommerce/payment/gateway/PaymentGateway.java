package com.ecommerce.payment.gateway;

import java.math.BigDecimal;
import java.util.UUID;

/** Port to the external payment provider (Stripe, Adyen, ...). Swap the adapter, keep the domain. */
public interface PaymentGateway {

    /** @param idempotencyKey the order id; a real provider uses it to deduplicate retried charges */
    ChargeResult charge(UUID idempotencyKey, BigDecimal amount);

    String refund(String providerReference);
}
