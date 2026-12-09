package com.ecommerce.inventory.repository;

import com.ecommerce.inventory.domain.ReservationStatus;
import com.ecommerce.inventory.domain.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<StockReservation, UUID> {
    boolean existsByOrderId(UUID orderId);
    List<StockReservation> findByOrderIdAndStatus(UUID orderId, ReservationStatus status);
}
