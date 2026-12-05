package com.ticketbooking.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ticketbooking.entity.Refund;
import com.ticketbooking.service.RefundService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController 
@RequestMapping("/api/refunds/")
public class RefundController {
    private final RefundService refundService;

    public RefundController(RefundService refundService){
        this.refundService = refundService;
    }
 @PostMapping("/{refundId}/verify")
    public Refund verifyRefundStatus(
            @PathVariable Long refundId) {

        return refundService.verifyRefundStatus(refundId);
    }
    
    
}
