package com.ecommerce.order.web;

import com.ecommerce.order.domain.CustomerOrder;
import com.ecommerce.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(UUID id, OrderStatus status, BigDecimal totalAmount, String failureReason,
                            Instant createdAt, List<OrderItemResponse> items) {
    public static OrderResponse from(CustomerOrder o) {
        return new OrderResponse(o.getId(), o.getStatus(), o.getTotalAmount(), o.getFailureReason(),
                o.getCreatedAt(), o.getItems().stream().map(OrderItemResponse::from).toList());
    }
}
