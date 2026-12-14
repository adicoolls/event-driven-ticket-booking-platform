package com.ticketbooking.service;

import com.ticketbooking.dto.CreateSeatRequest;
import com.ticketbooking.entity.Event;
import com.ticketbooking.entity.Seat;
import com.ticketbooking.exception.ResourceNotFoundException;
import com.ticketbooking.repository.EventRepository;
import com.ticketbooking.repository.SeatRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeatService {
    private final SeatRepository seats;
    private final EventRepository events;

    public SeatService(SeatRepository seats, EventRepository events) {
        this.seats = seats;
        this.events = events;
    }

    // NEW: Provision only valid, initially available seats within the event's configured capacity.
    @Transactional
    public Seat createSeat(CreateSeatRequest request) {
        Long eventId = request.event().id();
        Event event = events.findForUpdate(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        String seatNumber = request.seatNumber().strip();
        if (seats.existsByEventIdAndSeatNumberIgnoreCase(eventId, seatNumber)) {
            throw new IllegalStateException("Seat number already exists for this event");
        }
        if (event.getCapacity() != null && seats.countByEventId(eventId) >= event.getCapacity()) {
            throw new IllegalStateException("Event is at its seat capacity");
        }
        Seat seat = new Seat();
        seat.seat(seatNumber, event);
        return seats.save(seat);
    }

    public List<Seat> getAllSeats() {
        return seats.findAll();
    }

    public Seat getSeatById(Long id) {
        return seats.findById(id).orElseThrow(() -> new ResourceNotFoundException("Seat not found"));
    }
}
