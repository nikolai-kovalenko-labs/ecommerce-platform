package com.ecommerce.order.web;

import com.ecommerce.order.domain.CustomerOrder;
import com.ecommerce.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Lightweight row for the order-history list (no items -> no N+1). */
public record OrderSummary(UUID id, OrderStatus status, BigDecimal totalAmount, Instant createdAt) {
    public static OrderSummary from(CustomerOrder o) {
        return new OrderSummary(o.getId(), o.getStatus(), o.getTotalAmount(), o.getCreatedAt());
    }
}
