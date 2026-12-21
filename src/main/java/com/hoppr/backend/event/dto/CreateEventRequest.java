package com.hoppr.backend.event.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateEventRequest(
        @NotNull(message = "Category ID is required")
        Long categoryId,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        String description,

        @NotBlank(message = "Venue is required")
        @Size(max = 200, message = "Venue must be at most 200 characters")
        String venue,

        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City must be at most 100 characters")
        String city,

        @NotNull(message = "Start time is required")
        Instant startTime,

        @NotNull(message = "End time is required")
        Instant endTime,

        @NotNull(message = "Sales start time is required")
        Instant salesStart,

        @NotNull(message = "Sales end time is required")
        Instant salesEnd
) {
}
