package com.ticketbooking.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import org.hibernate.annotations.Formula;

@Entity
@Table(name = "events")
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String location;

    // NEW: Derive availability from the actual seat rows and keep provisioning capacity separately.
    @Formula("(select count(*) from seats s where s.event_id = id and s.booked = false)")
    private int availableSeats;
    private Integer capacity;
    @Column(precision = 12, scale = 2)
    private BigDecimal ticketPrice;
    private String currency;

    protected Event() {
    }

    public Event(String name, String location, int capacity, BigDecimal ticketPrice, String currency) {
        this.name = name;
        this.location = location;
        this.capacity = capacity;
        this.ticketPrice = ticketPrice;
        this.currency = currency;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getLocation() { return location; }
    public int getAvailableSeats() { return availableSeats; }
    public Integer getCapacity() { return capacity; }
    public BigDecimal getTicketPrice() { return ticketPrice; }
    public String getCurrency() { return currency; }

    // NEW: Update the current event price without changing existing payment attempts.
    public void updatePrice(BigDecimal ticketPrice, String currency) {
        this.ticketPrice = ticketPrice;
        this.currency = currency;
    }
}
