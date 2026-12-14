package com.ticketbooking.service;

import com.ticketbooking.dto.CreateEventRequest;
import com.ticketbooking.dto.EventPricingRequest;
import org.springframework.transaction.annotation.Transactional;
import com.ticketbooking.entity.Event;
import com.ticketbooking.exception.ResourceNotFoundException;
import com.ticketbooking.repository.EventRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class EventService {
    private final EventRepository events;

    public EventService(EventRepository events) {
        this.events = events;
    }

    // NEW: Save capacity and pricing and report missing events through the standard 404 handler.
    public Event createEvent(CreateEventRequest request) {
        return events.save(new Event(request.name(), request.location(), request.availableSeats(),
                request.ticketPrice(), request.currency()));
    }

    // NEW: Use the event row lock when changing its pricing.
    @Transactional
    public Event updatePricing(Long id, EventPricingRequest request) {
        Event event = events.findForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        event.updatePrice(request.ticketPrice(), request.currency());
        return event;
    }

    public List<Event> getAllEvents() {
        return events.findAll();
    }

    public Event getEventById(Long id) {
        return events.findById(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }
}
