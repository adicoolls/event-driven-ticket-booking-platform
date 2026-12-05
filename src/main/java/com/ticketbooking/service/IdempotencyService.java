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

    public Optional<Payment> findExistingPayment(String idempotencyKey){
        return paymentRepository.findByIdempotencyKey(idempotencyKey);
    }
}
