package com.ticketbooking.dto;
import jakarta.validation.constraints.NotNull;
public class BookingRequest {
    // NEW: The controller supplies the authenticated user ID.
    private Long userId;

    @NotNull(message = "Event ID is required")
    private Long eventId;

    @NotNull(message = "Seat ID is required")
    private Long seatId;

    private String token;


    public String getToken(){
        return token;
    }

    public void setToken(String token){
        this.token = token;
    }

    public Long getUserId(){
        return userId;
    }

    public void setUserId(Long userId){
        this.userId = userId;
    }

    public Long getSeatId(){
        return seatId;
    }

    public void setSeatId(Long seatId){
        this.seatId = seatId;
    }
    // NEW: Retain a missing ID for bean validation rather than unboxing it.
    public Long getEventId(){
        return eventId;
    }
    public void setEventId(Long eventId){
        this.eventId = eventId;
    }
}
