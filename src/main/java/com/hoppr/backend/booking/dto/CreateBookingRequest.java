package com.hoppr.backend.booking.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record CreateBookingRequest(
        @NotNull(message = "Event ID is required") 
        Long eventId,

        @NotEmpty(message = "At least one ticket item is required")
        @Valid List<BookingItemRequest> items
) {
}
