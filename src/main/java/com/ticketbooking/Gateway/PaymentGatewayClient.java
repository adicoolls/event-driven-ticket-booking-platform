package com.ticketbooking.Gateway;

public interface  PaymentGatewayClient {
    GatewayPaymentResponse getPaymentStatus(String gatewayPaymentId);
}
