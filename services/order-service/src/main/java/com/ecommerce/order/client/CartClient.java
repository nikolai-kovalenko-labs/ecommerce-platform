package com.ecommerce.order.client;

import com.ecommerce.common.web.ApiException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls Cart Service on behalf of the user by forwarding their JWT. */
@Component
public class CartClient {

    private final RestClient cartRestClient;

    public CartClient(RestClient cartRestClient) {
        this.cartRestClient = cartRestClient;
    }

    @Retry(name = "cartService")
    @CircuitBreaker(name = "cartService", fallbackMethod = "getCartFallback")
    public CartView getCart(String authorizationHeader) {
        return cartRestClient.get().uri("/api/cart")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve().body(CartView.class);
    }

    /** Public on purpose: Resilience4j invokes fallbacks reflectively. */
    public CartView getCartFallback(String authorizationHeader, Throwable cause) {
        if (cause instanceof ApiException apiException) {
            throw apiException;
        }
        throw ApiException.unavailable("Cart service is temporarily unavailable");
    }

    public void clearCart(String authorizationHeader) {
        cartRestClient.delete().uri("/api/cart")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve().toBodilessEntity();
    }
}
