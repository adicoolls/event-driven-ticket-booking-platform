package com.ticketbooking.repository;

import com.ticketbooking.entity.Payment;
import com.ticketbooking.entity.PaymentStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    // NEW: Keys from different customer accounts are independent.
    Optional<Payment> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    // NEW: Keep one active payment per booking and discover successful payments needing refunds.
    Optional<Payment> findFirstByBookingIdAndStatus(Long bookingId, PaymentStatus status);

    @Query("select p.paymentId from Payment p where p.status = :status")
    List<Long> findIdsByStatus(@Param("status") PaymentStatus status);

    @Query("""
            select p.paymentId from Payment p
            where p.status = :status and p.booking.status = 'CANCELLED'
            and not exists (select r.id from Refund r where r.payment = p)
            """)
    List<Long> findCancelledPaymentIdsWithoutRefund(@Param("status") PaymentStatus status);
}
