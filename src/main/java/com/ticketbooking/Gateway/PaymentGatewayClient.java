package com.ticketbooking.Gateway;

import java.math.BigDecimal;

public interface  PaymentGatewayClient {
    GatewayPaymentResponse getPaymentStatus(String gatewayPaymentId);

    GatewayPaymentResponse processPayment(
    Long bookingId,
    BigDecimal amount,
    String currency,
    String idempotencyKey
);
}
