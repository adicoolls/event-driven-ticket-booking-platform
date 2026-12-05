package com.ticketbooking.service;

import java.util.Objects;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import com.ticketbooking.repository.PaymentRepository;
import com.ticketbooking.entity.Payment;
import com.ticketbooking.entity.PaymentStatus;
import com.ticketbooking.Gateway.GatewayPaymentResponse;
import com.ticketbooking.Gateway.PaymentGatewayClient;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final PaymentGatewayClient paymentGatewayClient;
    private final BookingService bookingService;
    private final RefundService refundService;
    public PaymentService(PaymentRepository paymentRepository,
            PaymentGatewayClient paymentGatewayClient,
            BookingService bookingService,
        RefundService refundService) {
        this.paymentRepository = paymentRepository;
        this.paymentGatewayClient = paymentGatewayClient;
        this.bookingService = bookingService;
        this.refundService = refundService;
    }

    public Payment createPayment(Payment payment) {
        payment.setStatus(PaymentStatus.PENDING);
        return paymentRepository.save(payment);
    }
    @Transactional
    public Payment verifyPayment(Long paymentId) {
        // step 1 : Retrieve our payment record from Mysql
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("payment not found"));

        if(PaymentStatus.SUCCESS.equals(payment.getStatus()) &&
         "CONFIRMED".equals(payment.getBooking().getStatus())){
                return payment;
        }
        if(PaymentStatus.FAILED.equals(payment.getStatus()) &&
         "CANCELLED".equals(payment.getBooking().getStatus())){
            return payment;
        }
        
        if(PaymentStatus.SUCCESS.equals(PaymentStatus.SUCCESS) && 
        "PENDING".equals(payment.getBooking().getStatus())){
            bookingService.confirmPendingBooking(payment.getBooking().getId());
            return payment;
        }
        // step 2 : get the saved gateway payment Id
        String gatewayPaymentId = payment.getGatewayPaymentId();

        if (gatewayPaymentId == null || gatewayPaymentId.isBlank()) {
            throw new IllegalStateException(
                    "Gateway payment ID is not available yet");
        }

        // step 3: query the gateway
        GatewayPaymentResponse response = paymentGatewayClient.getPaymentStatus(gatewayPaymentId);

        if (response == null) {
            throw new IllegalStateException(
                    "Gateway response is unavailable; retry verification");
        }

        // step 4 : Verify transaction identity , amount , and currency
        boolean validPayment = Objects.equals(
                gatewayPaymentId,
                response.getGatewayPaymentId())
                && payment.getExpectedAmount() != null
                && response.getAmount() != null
                && payment.getExpectedAmount().compareTo(response.getAmount()) == 0
                && payment.getCurrency() != null
                && payment.getCurrency().equalsIgnoreCase(response.getCurrency());

        if (!validPayment) {
            throw new IllegalStateException(
                    "Payment details do not match; investigate discrepancy");
        }

        // update The local status based on the verified response

        String gatewayStatus = response.getStatus();
       if("SUCCESS".equalsIgnoreCase(gatewayStatus)){
           payment.setStatus(PaymentStatus.SUCCESS);

           //case 1: booking is still pending
           if("PENDING".equals(payment.getBooking().getStatus())){
              bookingService.confirmPendingBooking(payment.getBooking().getId());
           }

           //Case 2: booking was already cancelled
           else if("CANCELLED".equals(payment.getBooking().getStatus())){
            payment = paymentRepository.save(payment);
              refundService.initiateRefund(payment);

              return payment;
           }

           // case 3: booking has an unexpected status
           else if(!"CONFIRMED".equals(payment.getBooking().getStatus())){
                throw new IllegalStateException(
                    "Unexpected booking status:" + 
                    payment.getBooking().getStatus()
                );
           }
       }
        else if("FAILED".equalsIgnoreCase(gatewayStatus)){
            payment.setStatus(PaymentStatus.FAILED);

            if("PENDING".equals(payment.getBooking().getStatus())){
                bookingService.cancelPendingBooking(payment.getBooking().getId());
            }
        }
        else{
            return payment;
        }

        return paymentRepository.save(payment);

    }
}
