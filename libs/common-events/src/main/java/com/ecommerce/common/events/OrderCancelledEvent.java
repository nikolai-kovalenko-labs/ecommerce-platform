package com.ecommerce.common.events;

import java.util.UUID;

/** Compensation trigger: Inventory releases reserved stock, Notification tells the customer. */
public record OrderCancelledEvent(UUID orderId, UUID userId, String userEmail, String reason) {}
