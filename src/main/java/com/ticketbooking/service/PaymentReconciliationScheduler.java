package com.ticketbooking.service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


@Component
public class PaymentReconciliationScheduler {
    private final PaymentReconciliationService reconciliationService;
    public PaymentReconciliationScheduler(PaymentReconciliationService reconciliationService){
        this.reconciliationService = reconciliationService;
    }

    @Scheduled(fixedDelay = 60000)
    public void reconcilePayments(){
        reconciliationService.reconcilePendingPayment();
    }
}
