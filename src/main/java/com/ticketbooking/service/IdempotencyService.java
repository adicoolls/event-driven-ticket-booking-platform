package com.ticketbooking.service;
import com.ticketbooking.entity.Payment;
import com.ticketbooking.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import java.util.Optional;
@Service
public class IdempotencyService {
    private final PaymentRepository paymentRepository;
    public IdempotencyService(PaymentRepository paymentRepository){
        this.paymentRepository = paymentRepository;
    }

    // NEW: Match retries within the authenticated account.
    public Optional<Payment> findExistingPayment(Long userId, String idempotencyKey){
        return paymentRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
    }
}
