package com.ticketbooking.dto;

import com.ticketbooking.entity.Payment;
import com.ticketbooking.entity.PaymentStatus;
import java.math.BigDecimal;

// NEW: Return payment data without serializing Hibernate proxies or associated user records.
public record PaymentView(Long paymentId, Long bookingId, BigDecimal expectedAmount, String currency,
        PaymentStatus status, String gatewayPaymentId) {
    public static PaymentView from(Payment payment) {
        return new PaymentView(payment.getPaymentId(), payment.getBooking().getId(), payment.getExpectedAmount(),
                payment.getCurrency(), payment.getStatus(), payment.getGatewayPaymentId());
    }
}
