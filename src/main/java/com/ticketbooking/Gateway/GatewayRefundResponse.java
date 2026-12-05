package com.ticketbooking.Gateway;

import java.math.BigDecimal;

public class GatewayRefundResponse {

    private String gatewayRefundId;
    private String status;
    private BigDecimal amount;
    private String currency;

    public GatewayRefundResponse() {
    }

    public GatewayRefundResponse(
            String gatewayRefundId,
            String status,
            BigDecimal amount,
            String currency) {
        this.gatewayRefundId = gatewayRefundId;
        this.status = status;
        this.amount = amount;
        this.currency = currency;
    }

    public String getGatewayRefundId() {
        return gatewayRefundId;
    }

    public void setGatewayRefundId(String gatewayRefundId) {
        this.gatewayRefundId = gatewayRefundId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }
}
