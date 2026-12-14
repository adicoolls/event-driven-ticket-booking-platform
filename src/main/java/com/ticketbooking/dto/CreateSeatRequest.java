package com.ticketbooking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// NEW: Bind the existing event reference without deserializing server-owned inventory fields.
public record CreateSeatRequest(@NotBlank String seatNumber, @NotNull @Valid EventReference event) {
    public record EventReference(@NotNull Long id) {
    }
}
