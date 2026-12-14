package com.ticketbooking.controller;

import com.ticketbooking.dto.CreateSeatRequest;
import com.ticketbooking.entity.Seat;
import com.ticketbooking.service.SeatService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seats")
public class SeatController {
    private final SeatService seatService;

    public SeatController(SeatService seatService) {
        this.seatService = seatService;
    }

    // NEW: Validate seat creation input independently of the persistence model.
    @PostMapping
    public Seat createSeat(@Valid @RequestBody CreateSeatRequest request) {
        return seatService.createSeat(request);
    }

    @GetMapping
    public List<Seat> getAllSeats() {
        return seatService.getAllSeats();
    }

    @GetMapping("/{id}")
    public Seat getSeat(@PathVariable Long id) {
        return seatService.getSeatById(id);
    }
}
