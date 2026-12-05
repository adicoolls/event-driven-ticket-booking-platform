package com.ticketbooking.repository;
import com.ticketbooking.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface RefundRepository extends JpaRepository<Refund,Long> {

    Optional<Refund> findByPayment_PaymentId(Long PaymentId);
    
}
