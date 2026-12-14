package com.ticketbooking.controller;
import com.ticketbooking.dto.CreateEventRequest;
import com.ticketbooking.entity.Event;
import com.ticketbooking.service.EventService;
import org.springframework.web.bind.annotation.*;
import com.ticketbooking.dto.EventPricingRequest;
import jakarta.validation.Valid;
import java.util.List;
@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventService eventService;

    public EventController(EventService eventService){
        this.eventService = eventService;

    }
    @PostMapping 
    public Event createEvent(@Valid @RequestBody CreateEventRequest request){
        return eventService.createEvent(request);
    }

    @GetMapping 
    public List<Event> getAllEvents(){
        return eventService.getAllEvents();
    }

    // NEW: Supply ticket pricing for legacy events and adjust it for future checkout attempts.
    @PutMapping("/{id}/pricing")
    public Event updatePricing(@PathVariable Long id, @Valid @RequestBody EventPricingRequest request) {
        return eventService.updatePricing(id, request);
    }

    @GetMapping("/{id}")
    public Event getEvent(@PathVariable Long id){
        return eventService.getEventById(id);
    }
}
