package com.ticketbooking.service;

import com.ticketbooking.dto.PaymentRequest;
import com.ticketbooking.entity.Booking;
import java.math.BigDecimal;
import com.ticketbooking.entity.Payment;
import com.ticketbooking.entity.PaymentStatus;
import com.ticketbooking.repository.PaymentRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentCheckoutService {
    private final PaymentRepository payments;
    private final BookingService bookings;
    private final IdempotencyService idempotency;

    public PaymentCheckoutService(PaymentRepository payments, BookingService bookings, IdempotencyService idempotency) {
        this.payments = payments;
        this.bookings = bookings;
        this.idempotency = idempotency;
    }

    // NEW: Commit the local attempt before calling the gateway so retries have a stable reference.
    @Transactional
    public Payment createAttempt(PaymentRequest request, Long userId) {
        Booking booking = bookings.requireOwner(bookings.findForUpdate(request.bookingId()), userId);
        Optional<Payment> existing = idempotency.findExistingPayment(userId, request.idempotencyKey());
        if (existing.isPresent()) {
            Payment payment = existing.get();
            if (!payment.getBooking().getId().equals(booking.getId())) {

                throw new IllegalStateException("Idempotency key is already in use");
            }
            return payment;
        }
        if (!"PENDING".equals(booking.getStatus()) || bookings.isExpired(booking)) {
            throw new IllegalStateException("Booking is no longer open for payment");
        }
        if (payments.findFirstByBookingIdAndStatus(booking.getId(), PaymentStatus.PENDING).isPresent()
                || payments.findFirstByBookingIdAndStatus(booking.getId(), PaymentStatus.SUCCESS).isPresent()) {
            throw new IllegalStateException("Booking already has a payment attempt");
        }
        // NEW: Use the saved quote, with current event pricing as a fallback for older bookings.
        BigDecimal amount = booking.getQuotedPrice();
        String currency = booking.getQuotedCurrency();
        if (amount == null || currency == null) {
            amount = booking.getEvent().getTicketPrice();
            currency = booking.getEvent().getCurrency();
        }
        if (amount == null || currency == null) {
            throw new IllegalStateException("Event has no configured ticket price");
        }
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setUser(booking.getUser());
        payment.setExpectedAmount(amount);
        payment.setCurrency(currency);
        payment.setIdempotencyKey(request.idempotencyKey());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setCreatedAt(Instant.now());
        payment.setCheckoutRequested(true);
        return payments.save(payment);
    }
}
