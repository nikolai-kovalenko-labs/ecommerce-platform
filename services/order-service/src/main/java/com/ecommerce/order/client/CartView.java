package com.ecommerce.order.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CartView(List<Item> items) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(UUID productId, int quantity) {}
}
