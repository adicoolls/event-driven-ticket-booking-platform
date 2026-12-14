package com.ticketbooking.dto;

import com.ticketbooking.entity.Refund;
import com.ticketbooking.entity.RefundStatus;
import java.math.BigDecimal;

// NEW: Expose refund progress without serializing private payment associations.
public record RefundView(Long refundId, Long paymentId, BigDecimal amount, String currency,
        RefundStatus status, String gatewayRefundId) {
    public static RefundView from(Refund refund) {
        return new RefundView(refund.getId(), refund.getPayment().getPaymentId(), refund.getAmount(),
                refund.getCurrency(), refund.getStatus(), refund.getGatewayRefundId());
    }
}
