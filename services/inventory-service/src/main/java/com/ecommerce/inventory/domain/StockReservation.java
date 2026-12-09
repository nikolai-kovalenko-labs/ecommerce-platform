package com.ecommerce.inventory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_reservations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID orderId;

    @Column(nullable = false, updatable = false)
    private UUID productId;

    @Column(nullable = false, updatable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    @Column(nullable = false)
    private Instant updatedAt;

    public static StockReservation reserved(UUID orderId, UUID productId, int quantity) {
        StockReservation r = new StockReservation();
        r.orderId = orderId;
        r.productId = productId;
        r.quantity = quantity;
        r.status = ReservationStatus.RESERVED;
        r.updatedAt = Instant.now();
        return r;
    }

    public void moveTo(ReservationStatus next) {
        this.status = next;
        this.updatedAt = Instant.now();
    }
}
