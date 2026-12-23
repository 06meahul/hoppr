package com.hoppr.backend.booking.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.hoppr.backend.booking.entity.Booking;

public record BookingResponse(
        Long id,
        String bookingReference,
        Long eventId,
        String eventTitle,
        Booking.Status status,
        BigDecimal totalAmount,
        Instant reservedUntil,
        Instant createdAt,
        List<BookingItemResponse> items
) {
}
