package com.ecommerce.common.events;

import java.util.UUID;

/** Saga step 3 (failure): Payment Service -> Order Service (which then compensates). */
public record PaymentFailedEvent(UUID orderId, String reason) {}
