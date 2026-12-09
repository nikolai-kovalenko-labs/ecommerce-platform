package com.ecommerce.inventory.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InventoryItemTest {

    private InventoryItem item(int available) {
        return InventoryItem.create(UUID.randomUUID(), available);
    }

    @Test
    void reserveMovesStockFromAvailableToReserved() {
        InventoryItem item = item(10);
        item.reserve(4);
        assertEquals(6, item.getAvailable());
        assertEquals(4, item.getReserved());
    }

    @Test
    void cannotReserveMoreThanAvailable() {
        InventoryItem item = item(3);
        assertThrows(IllegalStateException.class, () -> item.reserve(4));
        assertEquals(3, item.getAvailable());
    }

    @Test
    void releaseIsTheExactInverseOfReserve() {
        InventoryItem item = item(10);
        item.reserve(4);
        item.release(4);
        assertEquals(10, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void commitConsumesReservedStockOnly() {
        InventoryItem item = item(10);
        item.reserve(4);
        item.commit(4);
        assertEquals(6, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void restockReturnsCommittedGoodsToAvailable() {
        InventoryItem item = item(10);
        item.reserve(4);
        item.commit(4);
        item.restock(4);
        assertEquals(10, item.getAvailable());
    }
}
