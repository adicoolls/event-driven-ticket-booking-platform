package com.ticketbooking.service;
import com.ticketbooking.entity.Payment;
import com.ticketbooking.entity.Refund;
import com.ticketbooking.entity.RefundStatus;
import com.ticketbooking.Gateway.RefundGatewayClient;
import com.ticketbooking.repository.RefundRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ticketbooking.Gateway.GatewayRefundResponse;
import java.time.Instant;

@Service
public class RefundService {

    private final RefundRepository refundRepository;
    private final RefundGatewayClient refundGatewayClient;

    public RefundService(
            RefundRepository refundRepository,
            RefundGatewayClient refundGatewayClient) {

        this.refundRepository = refundRepository;
        this.refundGatewayClient = refundGatewayClient;
    }

    @Transactional
    public Refund initiateRefund(Payment payment) {

        // Step 1: Validate the payment
        if (payment == null) {
            throw new IllegalArgumentException("Payment cannot be null");
        }

        if (payment.getPaymentId() == null) {
            throw new IllegalArgumentException(
                    "Payment must be saved before initiating a refund");
        }

        if (payment.getStatus() != com.ticketbooking.entity.PaymentStatus.SUCCESS) {
            throw new IllegalStateException(
                    "Only successful payments can be refunded");
        }

        // Step 2: Prevent duplicate refund records
        Refund existingRefund = refundRepository.findByPayment_PaymentId(payment.getPaymentId())
                .orElse(null);

        if (existingRefund != null) {
            return existingRefund;
        }

        // Step 3: Create the refund record
        Refund refund = new Refund();

        refund.setPayment(payment);
        refund.setAmount(payment.getExpectedAmount());
        refund.setCurrency(payment.getCurrency());
        refund.setStatus(RefundStatus.PENDING);
        refund.setCreatedAt(Instant.now());

        // Step 4: Save the refund before contacting the gateway
        refund = refundRepository.save(refund);

        // Step 5: Request the refund from the payment gateway
        String gatewayRefundId = refundGatewayClient.requestRefund(
                payment.getGatewayPaymentId(),
                payment.getExpectedAmount(),
                payment.getCurrency(),
                refund.getId().toString());

        // Step 6: Store the gateway refund reference
        refund.setGatewayRefundId(gatewayRefundId);

        return refundRepository.save(refund);
    }

    @Transactional
    public Refund verifyRefundStatus(Long refundId) {
        // 1 find the refund in mysql
        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new IllegalArgumentException("Refund not found"));

        // 2.get gateway refund ID
        String gatewayId = refund.getGatewayRefundId();

        if (gatewayId == null || gatewayId.isBlank()) {
            throw new IllegalStateException("Gateway refund id is missing");
        }
        // 3. check refund status with gateway
        GatewayRefundResponse response = refundGatewayClient.getRefundStatus(gatewayId);

        if (response == null) {
            throw new IllegalStateException("empty gateway response");

        }
        // 4. validate gateway response
        if (!gatewayId.equals(response.getGatewayRefundId())
                || response.getAmount() == null
                || response.getAmount().compareTo(refund.getAmount()) != 0
                || response.getCurrency() == null
                || !response.getCurrency().equalsIgnoreCase(
                        refund.getCurrency())) {
            throw new IllegalStateException("Refund details missing");
        }
        // 5. update the refund status
        String status = response.getStatus();
        if ("PENDING".equals(status)) {
            refund.setStatus(RefundStatus.PENDING);
        } else if ("SUCCESS".equals(status)) {
            refund.setStatus(RefundStatus.SUCCESS);
        } else if ("FAILED".equals(status)) {
            refund.setStatus(RefundStatus.FAILED);
        } else {
            throw new IllegalStateException("Unknown refund status");
        }
        // 6.save updated refund
        refund.setUpdatedAt(Instant.now());
        return refundRepository.save(refund);
    }
}