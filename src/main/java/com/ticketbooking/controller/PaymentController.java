package com.ticketbooking.controller;

import com.ticketbooking.entity.Payment;
import com.ticketbooking.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController 
@RequestMapping("/api/payments")
public class PaymentController {
     private final PaymentService paymentService;

     public PaymentController(PaymentService paymentService){
        this.paymentService = paymentService;
     }

     // create a payment
     @PostMapping
     public ResponseEntity<Payment> create(@RequestBody Payment payment){
           Payment createdPayment = paymentService.createPayment(payment);
           return ResponseEntity.ok(createdPayment);
     }

     // verify a payment
     @PostMapping("{paymentId}/verify")
     public ResponseEntity<Payment> verify(@PathVariable Long paymentId){
        Payment verifiedPayment = paymentService.verifyPayment(paymentId);
        return ResponseEntity.ok(verifiedPayment);
     }

}
