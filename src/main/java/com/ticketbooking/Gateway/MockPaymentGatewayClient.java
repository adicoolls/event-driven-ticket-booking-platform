
package com.ticketbooking.Gateway;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MockPaymentGatewayClient implements PaymentGatewayClient {

    // Stores payments using gateway payment ID
    private final Map<String, GatewayPaymentResponse> payments =
            new ConcurrentHashMap<>();

    // Stores payments using idempotency key
    private final Map<String, GatewayPaymentResponse> idempotentPayments =
            new ConcurrentHashMap<>();

    public void addMockPayment(
            String gatewayPaymentId,
            BigDecimal amount,
            String currency,
            String status) {

        GatewayPaymentResponse response = new GatewayPaymentResponse(
                gatewayPaymentId,
                status,
                amount,
                currency
        );

        payments.put(gatewayPaymentId, response);
    }

    @Override
    public GatewayPaymentResponse getPaymentStatus(String gatewayPaymentId) {
        return payments.get(gatewayPaymentId);
    }

    @Override
    public GatewayPaymentResponse processPayment(
            Long bookingId,
            BigDecimal amount,
            String currency,
            String idempotencyKey) {

        return idempotentPayments.computeIfAbsent(
                idempotencyKey,
                key -> {

                    String gatewayPaymentId = "GW-" + System.nanoTime();

                    GatewayPaymentResponse response =
                            new GatewayPaymentResponse(
                                    gatewayPaymentId,
                                    "SUCCESS",
                                    amount,
                                    currency
                            );

                    payments.put(gatewayPaymentId, response);

                    return response;
                }
        );
    }
}
