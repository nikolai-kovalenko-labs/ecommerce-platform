package com.ecommerce.common.events;

import java.math.BigDecimal;
import java.util.UUID;

/** Saga step 2 (happy path): Inventory Service -> Payment Service. */
public record InventoryReservedEvent(UUID orderId, UUID userId, String userEmail, BigDecimal totalAmount) {}
