package com.ticketbooking.controller;

import com.ticketbooking.dto.RefundView;
import java.util.List;
import com.ticketbooking.service.RefundService;
import com.ticketbooking.service.UserService;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/refunds")
public class RefundController {
    private final RefundService refunds;
    private final UserService users;

    public RefundController(RefundService refunds, UserService users) {
        this.refunds = refunds;
        this.users = users;
    }

    // NEW: Limit refund verification to the payment owner.
    @GetMapping
    public List<RefundView> getRefunds(Principal principal) {
        return refunds.getRefunds(users.getAuthenticatedId(principal));
    }

    @PostMapping("/{refundId}/verify")
    public RefundView verifyRefundStatus(@PathVariable Long refundId, Principal principal) {
        return RefundView.from(refunds.verifyRefundStatus(refundId, users.getAuthenticatedId(principal)));
    }
}
