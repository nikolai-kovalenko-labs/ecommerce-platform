package com.ecommerce.inventory.domain;

/** RESERVED -> COMMITTED (paid) -> RESTOCKED (refunded);  RESERVED -> RELEASED (cancelled). */
public enum ReservationStatus { RESERVED, COMMITTED, RELEASED, RESTOCKED }
