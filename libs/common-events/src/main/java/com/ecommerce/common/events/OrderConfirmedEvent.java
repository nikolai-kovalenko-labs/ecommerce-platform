package com.ecommerce.common.events;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderConfirmedEvent(UUID orderId, UUID userId, String userEmail, BigDecimal totalAmount) {}
