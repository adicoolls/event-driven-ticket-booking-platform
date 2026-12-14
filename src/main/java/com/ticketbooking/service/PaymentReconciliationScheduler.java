package com.ticketbooking.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PaymentReconciliationScheduler {
    private final PaymentReconciliationService reconciliation;

    public PaymentReconciliationScheduler(PaymentReconciliationService reconciliation) {
        this.reconciliation = reconciliation;
    }

    // NEW: Run lifecycle reconciliation once a minute after the previous run finishes.
    @Scheduled(fixedDelay = 60000, initialDelay = 60000)
    public void reconcile() {
        reconciliation.reconcile();
    }
}
