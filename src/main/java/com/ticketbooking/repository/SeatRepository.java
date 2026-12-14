package com.ticketbooking.repository;

import com.ticketbooking.entity.Seat;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.id = :seatId")
    Optional<Seat> findByIdForUpdate(@Param("seatId") Long seatId);

    // NEW: Enforce capacity and unique seat numbers during provisioning.
    long countByEventId(Long eventId);

    boolean existsByEventIdAndSeatNumberIgnoreCase(Long eventId, String seatNumber);
}
