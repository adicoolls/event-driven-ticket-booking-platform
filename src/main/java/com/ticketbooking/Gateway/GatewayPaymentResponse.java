package com.ticketbooking.Gateway;

import java.math.BigDecimal;
public class GatewayPaymentResponse {
     private String gatewayPaymentId;
     private String status;
     private BigDecimal amount;
     private String currency;

     public GatewayPaymentResponse(){

     }
        public GatewayPaymentResponse(
            String gatewayPaymentId,
            String status,
            BigDecimal amount,
            String currency) {
        this.gatewayPaymentId = gatewayPaymentId;
        this.status = status;
        this.amount = amount;
        this.currency = currency;
    }

    public String getGatewayPaymentId(){
        return gatewayPaymentId;
    }

    public void setGatewayPaymentId(String gatewayPaymentId){
        this.gatewayPaymentId = gatewayPaymentId;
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
