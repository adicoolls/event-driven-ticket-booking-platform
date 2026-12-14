package com.ticketbooking.service;

import com.ticketbooking.entity.PaymentStatus;
import com.ticketbooking.entity.RefundStatus;
import com.ticketbooking.repository.BookingRepository;
import com.ticketbooking.repository.PaymentRepository;
import com.ticketbooking.repository.RefundRepository;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentReconciliationService {
    private static final Logger log = LoggerFactory.getLogger(PaymentReconciliationService.class);
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final RefundService refundService;

    public PaymentReconciliationService(BookingRepository bookings, PaymentRepository payments,
            RefundRepository refunds, BookingService bookingService, PaymentService paymentService,
            RefundService refundService) {
        this.bookings = bookings;
        this.payments = payments;
        this.refunds = refunds;
        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.refundService = refundService;
    }

    // NEW: Expire abandoned bookings and reconcile each payment and refund in its own transaction.
    public void reconcile() {
        process(bookings.findExpiredIds(Instant.now()), "booking expiry", bookingService::expireBooking);
        process(payments.findIdsByStatus(PaymentStatus.PENDING), "payment verification", id -> {
            paymentService.prepareVerification(id, null);
            paymentService.verifyPayment(id, null);
        });
        process(payments.findCancelledPaymentIdsWithoutRefund(PaymentStatus.SUCCESS),
                "refund creation", refundService::queueRefund);
        process(refunds.findIdsByStatus(RefundStatus.PENDING), "refund verification",
                id -> refundService.verifyRefundStatus(id, null));
    }

    private void process(List<Long> ids, String operation, Consumer<Long> action) {
        for (Long id : ids) {
            try {
                action.accept(id);
            } catch (RuntimeException exception) {
                log.warn("{} failed for record {}", operation, id, exception);
            }
        }
    }
}
