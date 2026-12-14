package com.ticketbooking.repository;

import com.ticketbooking.entity.Booking;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    // NEW: Serialize state transitions and find both expired and legacy pending bookings.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findForUpdate(@Param("id") Long id);

    @Query("select b.id from Booking b where b.status = 'PENDING' and (b.expiresAt is null or b.expiresAt <= :now)")
    List<Long> findExpiredIds(@Param("now") Instant now);

    List<Booking> findByUserId(Long userId);
}
