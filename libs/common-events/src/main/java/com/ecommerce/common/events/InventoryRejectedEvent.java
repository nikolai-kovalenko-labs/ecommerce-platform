package com.ecommerce.common.events;

import java.util.UUID;

/** Saga step 2 (failure): Inventory Service -> Order Service. */
public record InventoryRejectedEvent(UUID orderId, String reason) {}
