package com.ticketbooking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// NEW: Accept a booking reference and retry key; ownership and price come from the server.
public record PaymentRequest(
        @NotNull Long bookingId,
        @NotBlank @Size(max = 100) String idempotencyKey) {
}
