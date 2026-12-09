package com.ecommerce.payment.web;

import com.ecommerce.common.security.AuthenticatedUser;
import com.ecommerce.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService payments;

    /** Payment status for an order (owner or admin). Payments themselves are initiated by the saga. */
    @GetMapping("/orders/{orderId}")
    public PaymentResponse status(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID orderId) {
        return PaymentResponse.from(payments.getForCaller(orderId, user));
    }

    @PostMapping("/orders/{orderId}/refund")
    public PaymentResponse refund(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID orderId) {
        return PaymentResponse.from(payments.refund(orderId, user));
    }
}
