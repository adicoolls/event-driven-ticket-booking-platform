package com.ticketbooking.controller;

import com.ticketbooking.service.SeatLockService;
import com.ticketbooking.service.UserService;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seat-locks/{seatId}")
public class SeatLockController {
    private final SeatLockService holds;
    private final UserService users;

    public SeatLockController(SeatLockService holds, UserService users) {
        this.holds = holds;
        this.users = users;
    }

    // NEW: Bind a hold to the signed-in account and return conflict when the seat is held.
    @PostMapping
    public SeatHold lockSeat(@PathVariable Long seatId, Principal principal) {
        String token = holds.lockSeat(seatId, users.getAuthenticatedId(principal));
        if (token == null) {
            throw new IllegalStateException("Seat is already held");
        }
        return new SeatHold(token);
    }

    @DeleteMapping
    public void releaseLock(@PathVariable Long seatId, @RequestHeader("X-Seat-Hold-Token") String token, Principal principal) {
        Long userId = users.getAuthenticatedId(principal);
        if (!holds.isLockOwner(seatId, userId, token) || !holds.releaseLock(seatId, token)) {
            throw new IllegalStateException("Hold is invalid or expired");
        }
    }

    public record SeatHold(String token) {
    }
}
