package com.ecommerce.order.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomerOrderTest {

    private CustomerOrder newOrder() {
        CustomerOrder order = CustomerOrder.create(UUID.randomUUID(), "a@b.com");
        order.addItem(UUID.randomUUID(), "Mat", 2, new BigDecimal("24.50"));
        order.addItem(UUID.randomUUID(), "Book", 1, new BigDecimal("39.90"));
        return order;
    }

    @Test
    void totalIsSumOfLines() {
        assertEquals(0, new BigDecimal("88.90").compareTo(newOrder().getTotalAmount()));
    }

    @Test
    void happyPathIsPendingConfirmedRefunded() {
        CustomerOrder order = newOrder();
        order.confirm();
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        order.refund();
        assertEquals(OrderStatus.REFUNDED, order.getStatus());
    }

    @Test
    void cancelledOrderCannotBeConfirmed() {
        CustomerOrder order = newOrder();
        order.cancel("Out of stock");

        assertEquals("Out of stock", order.getFailureReason());
        assertThrows(IllegalStateException.class, order::confirm);
    }

    @Test
    void pendingOrderCannotBeRefunded() {
        assertThrows(IllegalStateException.class, () -> newOrder().refund());
    }
}
