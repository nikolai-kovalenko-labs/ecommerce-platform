package com.ecommerce.product.web;

import com.ecommerce.product.domain.Product;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(UUID id, String name, String description, BigDecimal price, String sku,
                              UUID categoryId, String category, boolean active) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getSku(),
                p.getCategory().getId(), p.getCategory().getName(), p.isActive());
    }
}
