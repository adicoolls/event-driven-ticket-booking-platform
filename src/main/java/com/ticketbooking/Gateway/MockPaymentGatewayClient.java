
package com.ticketbooking.Gateway;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MockPaymentGatewayClient implements PaymentGatewayClient {

    private final Map<String, GatewayPaymentResponse> payments =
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
}
