package com.ecommerce.inventory.web;

import com.ecommerce.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventory;

    @GetMapping("/{productId}")
    public InventoryResponse get(@PathVariable UUID productId) {
        return InventoryResponse.from(inventory.get(productId));
    }

    /** Sets the absolute sellable quantity (e.g. after a warehouse delivery or stock-take). */
    @PutMapping("/{productId}")
    @PreAuthorize("hasRole('ADMIN')")
    public InventoryResponse setStock(@PathVariable UUID productId, @Valid @RequestBody SetStockRequest request) {
        return InventoryResponse.from(inventory.setStock(productId, request.available()));
    }
}
