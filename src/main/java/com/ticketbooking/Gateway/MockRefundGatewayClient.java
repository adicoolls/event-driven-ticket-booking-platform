
package com.ticketbooking.Gateway;

import com.ticketbooking.Gateway.GatewayRefundResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MockRefundGatewayClient implements RefundGatewayClient {

    private final ConcurrentHashMap<String, GatewayRefundResponse> refunds =
            new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, String> idempotencyKeys =
            new ConcurrentHashMap<>();

    @Override
    public String requestRefund(
            String gatewayPaymentId,
            BigDecimal amount,
            String currency,
            String idempotencyKey) {

        if (gatewayPaymentId == null || gatewayPaymentId.isBlank()
                || amount == null || amount.signum() <= 0
                || currency == null || currency.isBlank()
                || idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid refund request details"
            );
        }

        String existingRefundId = idempotencyKeys.get(idempotencyKey);

        if (existingRefundId != null) {
            return existingRefundId;
        }

        String gatewayRefundId = "refund_" + UUID.randomUUID();

        // NEW: Complete mock refunds by default so reconciliation can finish them locally.
        GatewayRefundResponse response = new GatewayRefundResponse(
                gatewayRefundId,
                "SUCCESS",
                amount,
                currency
        );

        refunds.put(gatewayRefundId, response);

        String previousRefundId = idempotencyKeys.putIfAbsent(
                idempotencyKey,
                gatewayRefundId
        );

        if (previousRefundId != null) {
            refunds.remove(gatewayRefundId);
            return previousRefundId;
        }

        return gatewayRefundId;
    }

    @Override
    public GatewayRefundResponse getRefundStatus(String gatewayRefundId) {

        if (gatewayRefundId == null || gatewayRefundId.isBlank()) {
            throw new IllegalArgumentException(
                    "Gateway refund ID cannot be empty"
            );
        }

        GatewayRefundResponse response = refunds.get(gatewayRefundId);

        if (response == null) {
            throw new IllegalArgumentException(
                    "Refund not found in mock gateway"
            );
        }

        return new GatewayRefundResponse(
                response.getGatewayRefundId(),
                response.getStatus(),
                response.getAmount(),
                response.getCurrency()
        );
    }

    // Used during development to simulate the gateway processing a refund.
    public void updateRefundStatus(String gatewayRefundId, String status) {

        if (!"PENDING".equals(status)
                && !"SUCCESS".equals(status)
                && !"FAILED".equals(status)) {
            throw new IllegalArgumentException(
                    "Invalid refund status"
            );
        }

        GatewayRefundResponse response = refunds.get(gatewayRefundId);

        if (response == null) {
            throw new IllegalArgumentException(
                    "Refund not found in mock gateway"
            );
        }

        response.setStatus(status);
    }
}
