package com.ecommerce.order.service;

import com.ecommerce.common.events.OrderCancelledEvent;
import com.ecommerce.common.events.OrderConfirmedEvent;
import com.ecommerce.common.events.OrderCreatedEvent;
import com.ecommerce.common.events.OrderItemData;
import com.ecommerce.common.events.Topics;
import com.ecommerce.common.security.AuthenticatedUser;
import com.ecommerce.common.web.ApiException;
import com.ecommerce.common.web.PageResponse;
import com.ecommerce.order.client.CartClient;
import com.ecommerce.order.client.CartView;
import com.ecommerce.order.client.ProductClient;
import com.ecommerce.order.client.ProductView;
import com.ecommerce.order.domain.CustomerOrder;
import com.ecommerce.order.domain.OrderStatus;
import com.ecommerce.order.messaging.OutboxService;
import com.ecommerce.order.repository.OrderRepository;
import com.ecommerce.order.web.OrderResponse;
import com.ecommerce.order.web.OrderSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private static final int MAX_QUANTITY_PER_ITEM = 100;

    private record Line(ProductView product, int quantity) {}

    private final OrderRepository orders;
    private final OutboxService outbox;
    private final ProductClient products;
    private final CartClient carts;
    private final TransactionTemplate tx;

    // ------------------------------------------------------------------ customer-facing use cases

    /**
     * Creates an order from the user's cart. Remote calls (cart, product) happen OUTSIDE the DB transaction
     * so a slow dependency never holds a connection; the order and its outbox event are saved atomically.
     */
    public OrderResponse checkout(AuthenticatedUser user, String authorizationHeader) {
        CartView cart = carts.getCart(authorizationHeader);
        if (cart == null || cart.items() == null || cart.items().isEmpty()) {
            throw ApiException.badRequest("Cart is empty");
        }

        // Order validation: re-check every line against the product catalog (never trust cart price snapshots)
        List<Line> lines = cart.items().stream().map(this::validate).toList();

        CustomerOrder saved = tx.execute(status -> {
            CustomerOrder order = CustomerOrder.create(user.id(), user.email());
            lines.forEach(l -> order.addItem(l.product().id(), l.product().name(), l.quantity(), l.product().price()));
            orders.save(order);
            outbox.enqueue(Topics.ORDER_CREATED, order.getId().toString(), toCreatedEvent(order));
            return order;
        });

        clearCartQuietly(authorizationHeader);
        return OrderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(AuthenticatedUser user, UUID orderId) {
        CustomerOrder order = orders.findById(orderId).orElseThrow(() -> orderNotFound(orderId));
        if (!order.getUserId().equals(user.id()) && !user.isAdmin()) {
            throw orderNotFound(orderId); // 404 instead of 403: don't reveal that the order exists
        }
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummary> history(AuthenticatedUser user, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by("createdAt").descending());
        return PageResponse.of(orders.findByUserId(user.id(), pageable).map(OrderSummary::from));
    }

    @Transactional
    public OrderResponse cancelByCustomer(AuthenticatedUser user, UUID orderId) {
        CustomerOrder order = orders.findById(orderId).orElseThrow(() -> orderNotFound(orderId));
        if (!order.getUserId().equals(user.id())) {
            throw orderNotFound(orderId);
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw ApiException.conflict("Only PENDING orders can be cancelled (current status: " + order.getStatus() + ")");
        }
        cancel(order, "Cancelled by customer");
        return OrderResponse.from(order);
    }

    // ------------------------------------------------------------------ saga participants (idempotent)

    @Transactional
    public void onInventoryRejected(UUID orderId, String reason) {
        cancelFromSaga(orderId, "Out of stock: " + reason);
    }

    @Transactional
    public void onPaymentFailed(UUID orderId, String reason) {
        cancelFromSaga(orderId, "Payment failed: " + reason);
    }

    @Transactional
    public void onPaymentCompleted(UUID orderId) {
        CustomerOrder order = orders.findById(orderId).orElseThrow(() -> orderNotFound(orderId));
        switch (order.getStatus()) {
            case CONFIRMED -> log.debug("Duplicate payment.completed for order {}, ignoring", orderId);
            case PENDING -> {
                order.confirm();
                outbox.enqueue(Topics.ORDER_CONFIRMED, orderId.toString(),
                        new OrderConfirmedEvent(orderId, order.getUserId(), order.getUserEmail(), order.getTotalAmount()));
            }
            default -> log.warn("payment.completed for order {} in status {} - manual refund may be required",
                    orderId, order.getStatus());
        }
    }

    @Transactional
    public void onPaymentRefunded(UUID orderId) {
        CustomerOrder order = orders.findById(orderId).orElseThrow(() -> orderNotFound(orderId));
        if (order.getStatus() == OrderStatus.CONFIRMED) {
            order.refund();
        } else {
            log.debug("payment.refunded for order {} in status {}, nothing to do", orderId, order.getStatus());
        }
    }

    // ------------------------------------------------------------------ helpers

    private Line validate(CartView.Item item) {
        if (item.quantity() < 1 || item.quantity() > MAX_QUANTITY_PER_ITEM) {
            throw ApiException.badRequest("Invalid quantity for product " + item.productId());
        }
        ProductView product = products.getProduct(item.productId());
        if (!product.active()) {
            throw ApiException.badRequest("Product is no longer available: " + product.name());
        }
        return new Line(product, item.quantity());
    }

    private void cancelFromSaga(UUID orderId, String reason) {
        CustomerOrder order = orders.findById(orderId).orElseThrow(() -> orderNotFound(orderId));
        if (order.getStatus() == OrderStatus.PENDING) {
            cancel(order, reason);
        } else {
            log.debug("Ignoring cancellation of order {} in status {}", orderId, order.getStatus());
        }
    }

    private void cancel(CustomerOrder order, String reason) {
        order.cancel(reason);
        outbox.enqueue(Topics.ORDER_CANCELLED, order.getId().toString(),
                new OrderCancelledEvent(order.getId(), order.getUserId(), order.getUserEmail(), reason));
    }

    private void clearCartQuietly(String authorizationHeader) {
        try {
            carts.clearCart(authorizationHeader);
        } catch (Exception e) {
            log.warn("Order created but cart could not be cleared: {}", e.getMessage());
        }
    }

    private static OrderCreatedEvent toCreatedEvent(CustomerOrder o) {
        var items = o.getItems().stream()
                .map(i -> new OrderItemData(i.getProductId(), i.getProductName(), i.getQuantity(), i.getUnitPrice()))
                .toList();
        return new OrderCreatedEvent(o.getId(), o.getUserId(), o.getUserEmail(), o.getTotalAmount(), items);
    }

    private static ApiException orderNotFound(UUID id) {
        return ApiException.notFound("Order not found: " + id);
    }
}
