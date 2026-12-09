package com.ecommerce.product.web;

import com.ecommerce.product.domain.Category;

import java.util.UUID;

public record CategoryResponse(UUID id, String name) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName());
    }
}
