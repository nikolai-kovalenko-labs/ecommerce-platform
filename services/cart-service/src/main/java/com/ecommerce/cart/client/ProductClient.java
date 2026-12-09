package com.ecommerce.cart.client;

import com.ecommerce.common.web.ApiException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.UUID;

/** Synchronous call to Product Service, protected by a retry and a circuit breaker. */
@Component
public class ProductClient {

    private final RestClient productRestClient;

    public ProductClient(RestClient productRestClient) {
        this.productRestClient = productRestClient;
    }

    @Retry(name = "productService")
    @CircuitBreaker(name = "productService", fallbackMethod = "getProductFallback")
    public ProductView getProduct(UUID productId) {
        try {
            return productRestClient.get().uri("/api/products/{id}", productId).retrieve().body(ProductView.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw ApiException.notFound("Product not found: " + productId);
        }
    }

    /** Public on purpose: Resilience4j invokes fallbacks reflectively. */
    public ProductView getProductFallback(UUID productId, Throwable cause) {
        if (cause instanceof ApiException apiException) {
            throw apiException; // business errors are not infrastructure failures
        }
        throw ApiException.unavailable("Product service is temporarily unavailable");
    }
}
