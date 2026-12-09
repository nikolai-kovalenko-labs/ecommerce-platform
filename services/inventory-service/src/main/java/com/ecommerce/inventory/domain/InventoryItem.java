package com.ecommerce.inventory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Stock for one product.  available = free to sell, reserved = held for PENDING orders.
 * Invariants (also enforced by DB CHECK constraints): available >= 0 and reserved >= 0.
 */
@Entity
@Table(name = "inventory_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InventoryItem {

    @Id
    private UUID productId;

    @Column(nullable = false)
    private int available;

    @Column(nullable = false)
    private int reserved;

    @Version
    private Long version;

    @Column(nullable = false)
    private Instant updatedAt;

    public static InventoryItem create(UUID productId, int available) {
        InventoryItem item = new InventoryItem();
        item.productId = productId;
        item.available = available;
        item.updatedAt = Instant.now();
        return item;
    }

    public boolean canReserve(int quantity) {
        return available >= quantity;
    }

    /** Hold stock for an order: available -> reserved. */
    public void reserve(int quantity) {
        if (!canReserve(quantity)) {
            throw new IllegalStateException("Insufficient stock for product " + productId);
        }
        available -= quantity;
        reserved += quantity;
        touch();
    }

    /** Payment succeeded: the held stock leaves the warehouse. */
    public void commit(int quantity) {
        reserved -= quantity;
        touch();
    }

    /** Order cancelled before payment: reserved -> available (saga compensation). */
    public void release(int quantity) {
        reserved -= quantity;
        available += quantity;
        touch();
    }

    /** Order refunded after commit: goods go back on the shelf. */
    public void restock(int quantity) {
        available += quantity;
        touch();
    }

    public void setAvailable(int newAvailable) {
        if (newAvailable < 0) {
            throw new IllegalArgumentException("available must be >= 0");
        }
        this.available = newAvailable;
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }
}
