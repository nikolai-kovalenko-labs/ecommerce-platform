package com.ecommerce.payment.domain;

/** INITIATED -> COMPLETED -> REFUNDED;  INITIATED -> FAILED. */
public enum PaymentStatus { INITIATED, COMPLETED, FAILED, REFUNDED }
