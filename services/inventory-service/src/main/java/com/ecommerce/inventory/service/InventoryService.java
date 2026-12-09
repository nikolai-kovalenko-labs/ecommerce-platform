package com.ecommerce.inventory.service;

import com.ecommerce.common.events.OrderCreatedEvent;
import com.ecommerce.common.events.OrderItemData;
import com.ecommerce.common.web.ApiException;
import com.ecommerce.inventory.domain.InventoryItem;
import com.ecommerce.inventory.domain.ReservationStatus;
import com.ecommerce.inventory.domain.StockReservation;
import com.ecommerce.inventory.repository.InventoryRepository;
import com.ecommerce.inventory.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventory;
    private final ReservationRepository reservations;

    // ------------------------------------------------------------------ stock management (admin)

    @Transactional(readOnly = true)
    public InventoryItem get(UUID productId) {
        return inventory.findById(productId)
                .orElseThrow(() -> ApiException.notFound("No inventory record for product " + productId));
    }

    @Transactional
    public InventoryItem setStock(UUID productId, int available) {
        InventoryItem item = inventory.findById(productId).orElse(null);
        if (item == null) {
            return inventory.save(InventoryItem.create(productId, available));
        }
        item.setAvailable(available);
        return item;
    }

    // ------------------------------------------------------------------ saga steps (all idempotent)

    /** All-or-nothing: either every line of the order is reserved, or nothing is changed. */
    @Transactional
    public ReservationOutcome reserve(OrderCreatedEvent order) {
        if (reservations.existsByOrderId(order.orderId())) {
            return ReservationOutcome.ok(); // redelivered event: already reserved
        }

        Map<UUID, Integer> wanted = new HashMap<>();
        for (OrderItemData line : order.items()) {
            wanted.merge(line.productId(), line.quantity(), Integer::sum);
        }

        Map<UUID, InventoryItem> locked = inventory.lockAllByIds(wanted.keySet()).stream()
                .collect(Collectors.toMap(InventoryItem::getProductId, i -> i));

        for (var line : wanted.entrySet()) {
            InventoryItem item = locked.get(line.getKey());
            if (item == null) {
                return ReservationOutcome.rejected("Unknown product " + line.getKey());
            }
            if (!item.canReserve(line.getValue())) {
                return ReservationOutcome.rejected("Insufficient stock for product " + line.getKey());
            }
        }
        wanted.forEach((productId, quantity) -> {
            locked.get(productId).reserve(quantity);
            reservations.save(StockReservation.reserved(order.orderId(), productId, quantity));
        });
        return ReservationOutcome.ok();
    }

    /** Payment completed: reserved stock is consumed. */
    @Transactional
    public void commit(UUID orderId) {
        transition(orderId, ReservationStatus.RESERVED, ReservationStatus.COMMITTED, InventoryItem::commit);
    }

    /** Order cancelled / payment failed: give reserved stock back (compensating action). */
    @Transactional
    public void release(UUID orderId) {
        transition(orderId, ReservationStatus.RESERVED, ReservationStatus.RELEASED, InventoryItem::release);
    }

    /** Payment refunded: put committed goods back on the shelf. */
    @Transactional
    public void restock(UUID orderId) {
        transition(orderId, ReservationStatus.COMMITTED, ReservationStatus.RESTOCKED, InventoryItem::restock);
    }

    private void transition(UUID orderId, ReservationStatus from, ReservationStatus to,
                            BiConsumer<InventoryItem, Integer> stockChange) {
        List<StockReservation> matching = reservations.findByOrderIdAndStatus(orderId, from);
        if (matching.isEmpty()) {
            log.debug("Nothing to move {} -> {} for order {} (already processed or never reserved)", from, to, orderId);
            return;
        }
        Map<UUID, InventoryItem> locked = inventory
                .lockAllByIds(matching.stream().map(StockReservation::getProductId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(InventoryItem::getProductId, i -> i));
        for (StockReservation r : matching) {
            stockChange.accept(locked.get(r.getProductId()), r.getQuantity());
            r.moveTo(to);
        }
    }
}
