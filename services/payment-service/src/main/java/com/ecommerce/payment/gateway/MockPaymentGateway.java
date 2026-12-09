package com.ecommerce.payment.gateway;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Fake provider for local development:
 *  - amounts above payment.mock.max-amount are declined (deterministic failure to demo the compensation saga)
 *  - payment.mock.transient-failure-rate simulates flaky infrastructure (exercises retry + circuit breaker)
 */
@Component
@Slf4j
public class MockPaymentGateway implements PaymentGateway {

    private final BigDecimal maxAmount;
    private final double transientFailureRate;

    public MockPaymentGateway(@Value("${payment.mock.max-amount:5000}") BigDecimal maxAmount,
                              @Value("${payment.mock.transient-failure-rate:0.1}") double transientFailureRate) {
        this.maxAmount = maxAmount;
        this.transientFailureRate = transientFailureRate;
    }

    @Override
    @Retry(name = "paymentGateway")
    @CircuitBreaker(name = "paymentGateway")
    public ChargeResult charge(UUID idempotencyKey, BigDecimal amount) {
        simulateFlakyNetwork();
        if (amount.compareTo(maxAmount) > 0) {
            return ChargeResult.declined("Card declined: amount exceeds limit of " + maxAmount);
        }
        return ChargeResult.approved("mock_ch_" + UUID.randomUUID());
    }

    @Override
    @Retry(name = "paymentGateway")
    @CircuitBreaker(name = "paymentGateway")
    public String refund(String providerReference) {
        simulateFlakyNetwork();
        return "mock_re_" + UUID.randomUUID();
    }

    private void simulateFlakyNetwork() {
        if (ThreadLocalRandom.current().nextDouble() < transientFailureRate) {
            log.debug("Simulated gateway timeout");
            throw new GatewayUnavailableException("Payment provider timed out");
        }
    }
}
