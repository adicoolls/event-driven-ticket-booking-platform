package com.ticketbooking.controller;

import com.ticketbooking.dto.BookingRequest;
import com.ticketbooking.entity.Booking;
import com.ticketbooking.service.BookingService;
import com.ticketbooking.service.UserService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookings;
    private final UserService users;

    public BookingController(BookingService bookings, UserService users) {
        this.bookings = bookings;
        this.users = users;
    }

    // NEW: Derive booking ownership from authentication and expose the owner's booking list.
    @PostMapping
    public Booking createBooking(@Valid @RequestBody BookingRequest request, Principal principal) {
        request.setUserId(users.getAuthenticatedId(principal));
        return bookings.createBooking(request);
    }

    @GetMapping
    public List<Booking> getAllBookings(Principal principal) {
        return bookings.getAllBookings(users.getAuthenticatedId(principal));
    }

    @GetMapping("/{id}")
    public Booking getBooking(@PathVariable Long id, Principal principal) {
        return bookings.getBookingById(id, users.getAuthenticatedId(principal));
    }

    @DeleteMapping("/{id}")
    public Booking cancelBooking(@PathVariable Long id, Principal principal) {
        return bookings.cancelBooking(id, users.getAuthenticatedId(principal));
    }
}
