package com.ecommerce.order.web;

import com.ecommerce.order.domain.OrderItem;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(UUID productId, String productName, int quantity, BigDecimal unitPrice) {
    public static OrderItemResponse from(OrderItem i) {
        return new OrderItemResponse(i.getProductId(), i.getProductName(), i.getQuantity(), i.getUnitPrice());
    }
}
