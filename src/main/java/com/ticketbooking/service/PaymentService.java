package com.ticketbooking.service;

import com.ticketbooking.Gateway.GatewayPaymentResponse;
import com.ticketbooking.Gateway.PaymentGatewayClient;
import com.ticketbooking.entity.Booking;
import com.ticketbooking.entity.Payment;
import com.ticketbooking.entity.PaymentStatus;
import com.ticketbooking.exception.ResourceNotFoundException;
import com.ticketbooking.repository.PaymentRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final PaymentGatewayClient gateway;
    private final BookingService bookings;
    private final EntityManager entityManager;

    public PaymentService(PaymentRepository payments, PaymentGatewayClient gateway,
            BookingService bookings, EntityManager entityManager) {
        this.payments = payments;
        this.gateway = gateway;
        this.bookings = bookings;
        this.entityManager = entityManager;
    }

    // NEW: Commit the dispatch marker before sending money requests so reconciliation can retry them.
    @Transactional
    public void prepareVerification(Long paymentId, Long userId) {
        Payment payment = getPayment(paymentId, userId);
        Booking booking = bookings.findForUpdate(payment.getBooking().getId());
        entityManager.refresh(payment, LockModeType.PESSIMISTIC_WRITE);
        if (bookings.isExpired(booking)) {
            bookings.cancelLockedBooking(booking);
        }
        if (payment.getStatus() == PaymentStatus.PENDING && payment.isCheckoutRequested()
                && !payment.isDispatched() && payment.getGatewayPaymentId() == null) {
            if ("PENDING".equals(booking.getStatus())) {
                payment.setDispatched(true);
            } else {
                payment.setStatus(PaymentStatus.FAILED);
            }
            payment.setUpdatedAt(Instant.now());
        }
    }

    // NEW: Only a matching gateway success can confirm a pending booking.
    @Transactional
    public Payment verifyPayment(Long paymentId, Long userId) {
        Payment payment = getPayment(paymentId, userId);
        Booking booking = bookings.findForUpdate(payment.getBooking().getId());
        entityManager.refresh(payment, LockModeType.PESSIMISTIC_WRITE);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return payment;
        }
        String gatewayId = payment.getGatewayPaymentId();
        GatewayPaymentResponse response;
        if (gatewayId == null && payment.isDispatched()) {
            response = gateway.processPayment(booking.getId(), payment.getExpectedAmount(), payment.getCurrency(),
                    "ticket-payment-" + paymentId);
        } else if (gatewayId != null && !gatewayId.isBlank()) {
            response = gateway.getPaymentStatus(gatewayId);
        } else {
            throw new IllegalStateException("Payment has no gateway reference");
        }
        if (response == null) {
            throw new IllegalStateException("Payment gateway response is unavailable");
        }
        if (response.getGatewayPaymentId() == null || response.getGatewayPaymentId().isBlank()
                || (gatewayId != null && !Objects.equals(gatewayId, response.getGatewayPaymentId()))
                || payment.getExpectedAmount() == null || response.getAmount() == null
                || payment.getExpectedAmount().compareTo(response.getAmount()) != 0
                || payment.getCurrency() == null || !payment.getCurrency().equalsIgnoreCase(response.getCurrency())) {
            throw new IllegalStateException("Payment gateway details do not match");
        }
        if (bookings.isExpired(booking)) {
            bookings.cancelLockedBooking(booking);
        }
        // NEW: Keep unknown or malformed gateway statuses out of the local payment state.
        String gatewayStatus = response.getStatus();
        if (!"PENDING".equalsIgnoreCase(gatewayStatus) && !"SUCCESS".equalsIgnoreCase(gatewayStatus)
                && !"FAILED".equalsIgnoreCase(gatewayStatus)) {
            throw new IllegalStateException("Unknown payment gateway status");
        }
        payment.setGatewayPaymentId(response.getGatewayPaymentId());
        payment.setUpdatedAt(Instant.now());
        if ("SUCCESS".equalsIgnoreCase(gatewayStatus)) {
            payment.setStatus(PaymentStatus.SUCCESS);
            if ("PENDING".equals(booking.getStatus())) {
                booking.setStatus("CONFIRMED");
            }
        } else if ("FAILED".equalsIgnoreCase(gatewayStatus)) {
            payment.setStatus(PaymentStatus.FAILED);
            if ("PENDING".equals(booking.getStatus())) {
                bookings.cancelLockedBooking(booking);
            }
        }
        return payment;
    }

    private Payment getPayment(Long paymentId, Long userId) {
        Payment payment = payments.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (userId != null && !payment.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Payment not found");
        }
        return payment;
    }
}
