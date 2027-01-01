package com.hoppr.backend.payment.dto;

import com.hoppr.backend.booking.entity.Booking;
import com.hoppr.backend.payment.entity.Payment;
import com.hoppr.backend.ticket.dto.TicketResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PaymentResponse(
        Long id,
        Long bookingId,
        String bookingReference,
        BigDecimal amount,
        Payment.Status status,
        Booking.Status bookingStatus,
        Instant createdAt,
        List<TicketResponse> tickets
) {
}
