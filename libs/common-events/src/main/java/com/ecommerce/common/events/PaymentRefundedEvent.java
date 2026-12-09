package com.ecommerce.common.events;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentRefundedEvent(UUID orderId, String userEmail, BigDecimal amount) {}
