package com.ticketbooking.service;
import com.ticketbooking.entity.Payment;
import com.ticketbooking.entity.PaymentStatus;
import com.ticketbooking.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
public class PaymentReconciliationService {
        private final PaymentRepository paymentRepository;
        private final PaymentService paymentService;
        
        public PaymentReconciliationService(PaymentRepository paymentRepository,
            PaymentService paymentService
        ){
            this.paymentRepository = paymentRepository;
            this.paymentService = paymentService;
        }

    
     public void reconcilePendingPayment(){

          List<Payment> pendingPayments = 
             paymentRepository.findByStatus(PaymentStatus.PENDING);

          for(Payment payment : pendingPayments){
            try{
                paymentService.verifyPayment(payment.getPaymentId());
            }catch(Exception e){
                 System.out.println(
                    "Payment verification failed for ID: "
                    + payment.getPaymentId()
                );
            }
          }
     }   
}
