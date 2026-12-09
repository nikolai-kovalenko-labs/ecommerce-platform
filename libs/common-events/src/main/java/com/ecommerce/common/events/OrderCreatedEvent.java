package com.ecommerce.common.events;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Saga step 1: Order Service -> Inventory Service. */
public record OrderCreatedEvent(UUID orderId, UUID userId, String userEmail,
                                BigDecimal totalAmount, List<OrderItemData> items) {}
