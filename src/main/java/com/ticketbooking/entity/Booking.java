package com.ticketbooking.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "event_id")
    private Event event;

    @ManyToOne
    @JoinColumn(name = "seat_id")
    private Seat seat;

    private String status;

    // NEW: Persist the deadline independently of the temporary Redis hold.
    private Instant expiresAt;

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    // NEW: Preserve the quoted ticket price through later event price changes.
    @Column(precision = 12, scale = 2)
    private BigDecimal quotedPrice;
    private String quotedCurrency;

    public BigDecimal getQuotedPrice() {
        return quotedPrice;
    }

    public String getQuotedCurrency() {
        return quotedCurrency;
    }

    public void quotePrice(BigDecimal price, String currency) {
        quotedPrice = price;
        quotedCurrency = currency;
    }

    public Booking() {
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Event getEvent() {
        return event;
    }

    public void setEvent(Event event) {
        this.event = event;
    }

    public Seat getSeat() {
        return seat;
    }

    public void setSeat(Seat seat) {
        this.seat = seat;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}