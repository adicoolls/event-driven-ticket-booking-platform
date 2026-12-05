package com.ticketbooking.repository;
import com.ticketbooking.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ticketbooking.entity.PaymentStatus;
import java.util.List;
import java.util.Optional;
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByStatus(PaymentStatus status);
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
}
