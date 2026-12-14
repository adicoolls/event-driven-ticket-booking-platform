package com.ticketbooking.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

// NEW: Let administrators configure pricing for events created before checkout used server-owned prices.
public record EventPricingRequest(
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal ticketPrice,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {
}
