package com.ecommerce.payment.gateway;

/** Transient provider failure (timeout, 5xx): worth retrying, unlike a business decline. */
public class GatewayUnavailableException extends RuntimeException {
    public GatewayUnavailableException(String message) {
        super(message);
    }
}
