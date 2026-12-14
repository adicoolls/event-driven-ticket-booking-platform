package com.ticketbooking.service;

import com.ticketbooking.Gateway.GatewayRefundResponse;
import com.ticketbooking.Gateway.RefundGatewayClient;
import com.ticketbooking.dto.RefundView;
import com.ticketbooking.entity.Payment;
import java.util.List;
import com.ticketbooking.entity.PaymentStatus;
import com.ticketbooking.entity.Refund;
import com.ticketbooking.entity.RefundStatus;
import com.ticketbooking.exception.ResourceNotFoundException;
import com.ticketbooking.repository.PaymentRepository;
import com.ticketbooking.repository.RefundRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefundService {
    private final RefundRepository refunds;
    private final PaymentRepository payments;
    private final BookingService bookings;
    private final RefundGatewayClient gateway;

    public RefundService(RefundRepository refunds, PaymentRepository payments, BookingService bookings,
            RefundGatewayClient gateway) {
        this.refunds = refunds;
        this.payments = payments;
        this.bookings = bookings;
        this.gateway = gateway;
    }

    // NEW: Commit a refund record for a paid cancellation before contacting the refund gateway.
    @Transactional
    public void queueRefund(Long paymentId) {
        Payment payment = payments.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        bookings.findForUpdate(payment.getBooking().getId());
        if (payment.getStatus() != PaymentStatus.SUCCESS
                || !"CANCELLED".equals(payment.getBooking().getStatus())) {
            return;
        }
        if (refunds.findByPayment_PaymentId(paymentId).isPresent()) {
            return;
        }
        Refund refund = new Refund();
        refund.setPayment(payment);
        refund.setAmount(payment.getExpectedAmount());
        refund.setCurrency(payment.getCurrency());
        refund.setStatus(RefundStatus.PENDING);
        refund.setCreatedAt(Instant.now());
        refunds.save(refund);
    }

    // NEW: Let customers discover their automatically queued refunds and their current status.
    @Transactional(readOnly = true)
    public List<RefundView> getRefunds(Long userId) {
        return refunds.findByPaymentUserIdOrderByIdDesc(userId).stream().map(RefundView::from).toList();
    }

    // NEW: Use the persisted refund ID as a stable gateway retry key.
    @Transactional
    public Refund verifyRefundStatus(Long refundId, Long userId) {
        Refund refund = refunds.findForUpdate(refundId)
                .orElseThrow(() -> new ResourceNotFoundException("Refund not found"));
        if (userId != null && !refund.getPayment().getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Refund not found");
        }
        if (refund.getStatus() != RefundStatus.PENDING) {
            return refund;
        }

        String gatewayId = refund.getGatewayRefundId();
        if (gatewayId == null || gatewayId.isBlank()) {
            gatewayId = gateway.requestRefund(refund.getPayment().getGatewayPaymentId(),
                    refund.getAmount(), refund.getCurrency(), refund.getId().toString());
            if (gatewayId == null || gatewayId.isBlank()) {
                throw new IllegalStateException("Refund gateway did not return a reference");
            }
            refund.setGatewayRefundId(gatewayId);
            refund.setUpdatedAt(Instant.now());
            return refund;
        }

        GatewayRefundResponse response = gateway.getRefundStatus(gatewayId);
        if (response == null || !gatewayId.equals(response.getGatewayRefundId())
                || response.getAmount() == null || response.getAmount().compareTo(refund.getAmount()) != 0
                || !refund.getCurrency().equalsIgnoreCase(response.getCurrency())) {
            throw new IllegalStateException("Refund gateway details do not match");
        }
        if ("SUCCESS".equalsIgnoreCase(response.getStatus())) {
            refund.setStatus(RefundStatus.SUCCESS);
        } else if ("FAILED".equalsIgnoreCase(response.getStatus())) {
            refund.setStatus(RefundStatus.FAILED);
        } else if (!"PENDING".equalsIgnoreCase(response.getStatus())) {
            throw new IllegalStateException("Unknown refund status");
        }
        refund.setUpdatedAt(Instant.now());
        return refund;
    }
}
