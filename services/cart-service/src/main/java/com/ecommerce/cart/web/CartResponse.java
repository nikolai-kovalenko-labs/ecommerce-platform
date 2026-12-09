package com.ecommerce.cart.web;

import com.ecommerce.cart.domain.CartItem;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(List<CartItem> items, int totalItems, BigDecimal totalAmount) {

    public static CartResponse of(List<CartItem> items) {
        int count = items.stream().mapToInt(CartItem::quantity).sum();
        BigDecimal total = items.stream().map(CartItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(items, count, total);
    }
}
