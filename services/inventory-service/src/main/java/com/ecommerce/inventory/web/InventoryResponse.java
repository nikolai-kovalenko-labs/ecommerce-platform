package com.ecommerce.inventory.web;

import com.ecommerce.inventory.domain.InventoryItem;

import java.util.UUID;

public record InventoryResponse(UUID productId, int available, int reserved) {
    public static InventoryResponse from(InventoryItem i) {
        return new InventoryResponse(i.getProductId(), i.getAvailable(), i.getReserved());
    }
}
