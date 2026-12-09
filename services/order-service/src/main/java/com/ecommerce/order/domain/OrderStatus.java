package com.ecommerce.order.domain;

/**
 * PENDING   -> CONFIRMED  (payment completed)
 * PENDING   -> CANCELLED  (stock rejected / payment failed / cancelled by customer)
 * CONFIRMED -> REFUNDED   (payment refunded)
 */
public enum OrderStatus { PENDING, CONFIRMED, CANCELLED, REFUNDED }
