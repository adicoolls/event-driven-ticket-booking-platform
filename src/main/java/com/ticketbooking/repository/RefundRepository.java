package com.ticketbooking.repository;

import com.ticketbooking.entity.Refund;
import com.ticketbooking.entity.RefundStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    Optional<Refund> findByPayment_PaymentId(Long paymentId);

    // NEW: Find refund records for the authenticated account.
    List<Refund> findByPaymentUserIdOrderByIdDesc(Long userId);

    // NEW: Serialize refund dispatch and find pending refunds for reconciliation.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Refund r where r.id = :id")
    Optional<Refund> findForUpdate(@Param("id") Long id);

    @Query("select r.id from Refund r where r.status = :status")
    List<Long> findIdsByStatus(@Param("status") RefundStatus status);
}
