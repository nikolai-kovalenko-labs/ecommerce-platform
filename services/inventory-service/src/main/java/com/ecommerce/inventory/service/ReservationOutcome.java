package com.ecommerce.inventory.service;

public record ReservationOutcome(boolean success, String reason) {
    public static ReservationOutcome ok() { return new ReservationOutcome(true, null); }
    public static ReservationOutcome rejected(String reason) { return new ReservationOutcome(false, reason); }
}
