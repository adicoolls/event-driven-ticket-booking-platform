package com.ticketbooking.Gateway;

import java.math.BigDecimal;

public interface RefundGatewayClient {

    String requestRefund(
            String gatewayPaymentId,
            BigDecimal amount,
            String currency,
            String idempotencyKey
    );
    GatewayRefundResponse getRefundStatus(String gatewayRefundId);
    
}