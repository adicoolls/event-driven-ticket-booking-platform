package com.ticketbooking.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

// NEW: Bind event input explicitly and set the server-owned ticket price.
public record CreateEventRequest(
        @NotBlank String name,
        @NotBlank String location,
        @Positive int availableSeats,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal ticketPrice,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {
}
