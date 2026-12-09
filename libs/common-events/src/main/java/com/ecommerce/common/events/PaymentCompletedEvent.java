package com.ecommerce.common.events;

import java.math.BigDecimal;
import java.util.UUID;

/** Saga step 3 (happy path): Payment Service -> Order + Inventory. */
public record PaymentCompletedEvent(UUID orderId, UUID paymentId, BigDecimal amount) {}
