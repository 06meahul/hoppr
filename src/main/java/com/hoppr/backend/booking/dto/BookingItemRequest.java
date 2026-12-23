package com.hoppr.backend.booking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookingItemRequest(
        @NotNull(message = "Ticket type ID is required") 
        Long ticketTypeId,

        @Min(value = 1, message = "Quantity must be at least 1") 
        int quantity
) {
}
