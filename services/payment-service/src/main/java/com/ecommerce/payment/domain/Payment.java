package com.ecommerce.payment.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** UNIQUE in the DB: one payment per order, which makes event redelivery harmless. */
    @Column(nullable = false, updatable = false, unique = true)
    private UUID orderId;

    @Column(nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, updatable = false)
    private String userEmail;

    @Column(nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    private String providerReference;

    private String failureReason;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    public static Payment initiate(UUID orderId, UUID userId, String userEmail, BigDecimal amount) {
        Payment p = new Payment();
        p.orderId = orderId;
        p.userId = userId;
        p.userEmail = userEmail;
        p.amount = amount;
        p.status = PaymentStatus.INITIATED;
        p.createdAt = Instant.now();
        p.updatedAt = p.createdAt;
        return p;
    }

    public void complete(String providerReference) {
        require(PaymentStatus.INITIATED, "complete");
        this.status = PaymentStatus.COMPLETED;
        this.providerReference = providerReference;
        touch();
    }

    public void fail(String reason) {
        require(PaymentStatus.INITIATED, "fail");
        this.status = PaymentStatus.FAILED;
        this.failureReason = reason;
        touch();
    }

    public void refund() {
        require(PaymentStatus.COMPLETED, "refund");
        this.status = PaymentStatus.REFUNDED;
        touch();
    }

    private void require(PaymentStatus expected, String action) {
        if (status != expected) {
            throw new IllegalStateException("Cannot " + action + " a payment in status " + status);
        }
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }
}
