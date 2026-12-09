package com.ecommerce.cart.domain;

import java.math.BigDecimal;
import java.util.UUID;

/** Price is a snapshot taken when the item was added; Order Service re-validates it at checkout. */
public record CartItem(UUID productId, String name, BigDecimal unitPrice, int quantity) {

    public CartItem withQuantity(int newQuantity) {
        return new CartItem(productId, name, unitPrice, newQuantity);
    }

    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
