package com.ecommerce.order.web;

import com.ecommerce.common.security.AuthenticatedUser;
import com.ecommerce.common.web.PageResponse;
import com.ecommerce.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orders;

    /** Creates an order from the caller's cart. Returns 201 with status PENDING; the saga completes asynchronously. */
    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@AuthenticationPrincipal AuthenticatedUser user,
                                  @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return orders.checkout(user, authorization);
    }

    @GetMapping
    public PageResponse<OrderSummary> history(@AuthenticationPrincipal AuthenticatedUser user,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return orders.history(user, page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return orders.getOrder(user, id);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return orders.cancelByCustomer(user, id);
    }
}
