package com.ticketbooking.service;

import com.ticketbooking.dto.BookingRequest;
import com.ticketbooking.entity.Booking;
import com.ticketbooking.entity.Seat;
import com.ticketbooking.entity.User;
import com.ticketbooking.exception.ResourceNotFoundException;
import com.ticketbooking.repository.BookingRepository;
import com.ticketbooking.repository.SeatRepository;
import com.ticketbooking.repository.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class BookingService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BookingService.class);
    private static final Duration CHECKOUT_WINDOW = Duration.ofMinutes(15);
    private final BookingRepository bookings;
    private final UserRepository users;
    private final SeatRepository seats;
    private final SeatLockService holds;

    public BookingService(BookingRepository bookings, UserRepository users, SeatRepository seats, SeatLockService holds) {
        this.bookings = bookings;
        this.users = users;
        this.seats = seats;
        this.holds = holds;
    }

    // NEW: Persist a checkout deadline and let the seat row be the source of inventory.
    @Transactional
    public Booking createBooking(BookingRequest request) {
        User user = users.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Seat seat = seats.findByIdForUpdate(request.getSeatId())
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found"));
        if (seat.getEvent() == null || !seat.getEvent().getId().equals(request.getEventId())) {
            throw new IllegalArgumentException("Seat does not belong to the requested event");
        }
        if (!holds.isLockOwner(seat.getId(), user.getId(), request.getToken())) {
            throw new IllegalStateException("Invalid or expired seat hold");
        }
        if (seat.isBooked()) {
            throw new IllegalStateException("Seat is already booked");
        }
        seat.setBooked(true);
        Booking booking = new Booking();
        booking.setUser(user);
        booking.setEvent(seat.getEvent());
        booking.setSeat(seat);
        booking.setStatus("PENDING");
        // NEW: Snapshot the ticket price the customer sees with this reservation.
        booking.quotePrice(seat.getEvent().getTicketPrice(), seat.getEvent().getCurrency());
        booking.setExpiresAt(Instant.now().plus(CHECKOUT_WINDOW));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    holds.releaseLock(seat.getId(), request.getToken());
                } catch (org.springframework.dao.DataAccessException exception) {
                    log.warn("Could not release seat hold for booking {}", booking.getId(), exception);
                }
            }
        });
        return bookings.save(booking);
    }

    // NEW: Scope reads and cancellation to the booking owner.
    public List<Booking> getAllBookings(Long userId) {
        return bookings.findByUserId(userId);
    }

    public Booking getBookingById(Long id, Long userId) {
        return requireOwner(bookings.findById(id).orElseThrow(this::bookingNotFound), userId);
    }

    @Transactional
    public Booking cancelBooking(Long id, Long userId) {
        Booking booking = requireOwner(findForUpdate(id), userId);
        return cancelLockedBooking(booking);
    }

    // NEW: Expiration, payment verification and cancellation share the same locked transition.
    @Transactional
    public void expireBooking(Long id) {
        Booking booking = findForUpdate(id);
        if (isExpired(booking)) {
            cancelLockedBooking(booking);
        }
    }

    public Booking findForUpdate(Long id) {
        return bookings.findForUpdate(id).orElseThrow(this::bookingNotFound);
    }

    public Booking requireOwner(Booking booking, Long userId) {
        if (!booking.getUser().getId().equals(userId)) {
            throw bookingNotFound();
        }
        return booking;
    }

    public boolean isExpired(Booking booking) {
        return "PENDING".equals(booking.getStatus())
                && (booking.getExpiresAt() == null || !booking.getExpiresAt().isAfter(Instant.now()));
    }

    Booking cancelLockedBooking(Booking booking) {
        if (!"CANCELLED".equals(booking.getStatus())) {
            Seat seat = seats.findByIdForUpdate(booking.getSeat().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Seat not found"));
            seat.setBooked(false);
            booking.setStatus("CANCELLED");
        }
        return booking;
    }

    private ResourceNotFoundException bookingNotFound() {
        return new ResourceNotFoundException("Booking not found");
    }
}
