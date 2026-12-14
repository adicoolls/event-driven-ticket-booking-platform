package com.ticketbooking.controller;

import com.ticketbooking.dto.PaymentRequest;
import com.ticketbooking.dto.PaymentView;
import com.ticketbooking.entity.Payment;
import com.ticketbooking.service.PaymentCheckoutService;
import com.ticketbooking.service.PaymentService;
import com.ticketbooking.service.UserService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentCheckoutService checkout;
    private final PaymentService payments;
    private final UserService users;

    public PaymentController(PaymentCheckoutService checkout, PaymentService payments, UserService users) {
        this.checkout = checkout;
        this.payments = payments;
        this.users = users;
    }

    // NEW: Accept checkout input and verify the durable attempt under the authenticated account.
    @PostMapping
    public PaymentView create(@Valid @RequestBody PaymentRequest request, Principal principal) {
        Long userId = users.getAuthenticatedId(principal);
        Payment payment = checkout.createAttempt(request, userId);
        return verifyPayment(payment.getPaymentId(), userId);
    }

    @PostMapping("/{paymentId}/verify")
    public PaymentView verify(@PathVariable Long paymentId, Principal principal) {
        return verifyPayment(paymentId, users.getAuthenticatedId(principal));
    }

    private PaymentView verifyPayment(Long paymentId, Long userId) {
        payments.prepareVerification(paymentId, userId);
        return PaymentView.from(payments.verifyPayment(paymentId, userId));
    }
}
