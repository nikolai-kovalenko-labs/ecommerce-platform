package com.ecommerce.order.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Aggregate root. All state transitions go through this class so invalid ones are impossible. */
@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, updatable = false)
    private String userEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO.setScale(2);

    private String failureReason;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version; // optimistic locking: concurrent saga events cannot silently overwrite each other

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    public static CustomerOrder create(UUID userId, String userEmail) {
        CustomerOrder o = new CustomerOrder();
        o.userId = userId;
        o.userEmail = userEmail;
        o.status = OrderStatus.PENDING;
        o.createdAt = Instant.now();
        o.updatedAt = o.createdAt;
        return o;
    }

    public void addItem(UUID productId, String productName, int quantity, BigDecimal unitPrice) {
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException("Items can only be added to a PENDING order");
        }
        items.add(new OrderItem(this, productId, productName, quantity, unitPrice));
        totalAmount = totalAmount.add(unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }

    public void confirm() {
        requireStatus(OrderStatus.PENDING, "confirm");
        transitionTo(OrderStatus.CONFIRMED, null);
    }

    public void cancel(String reason) {
        requireStatus(OrderStatus.PENDING, "cancel");
        transitionTo(OrderStatus.CANCELLED, reason);
    }

    public void refund() {
        requireStatus(OrderStatus.CONFIRMED, "refund");
        transitionTo(OrderStatus.REFUNDED, null);
    }

    private void requireStatus(OrderStatus expected, String action) {
        if (status != expected) {
            throw new IllegalStateException("Cannot " + action + " an order in status " + status);
        }
    }

    private void transitionTo(OrderStatus next, String reason) {
        this.status = next;
        this.failureReason = reason;
        this.updatedAt = Instant.now();
    }
}
