package com.hoppr.backend.ticket.dto;

import com.hoppr.backend.ticket.entity.Ticket;

import java.time.Instant;

public record TicketResponse(
        Long id,
        String ticketNumber,
        Long bookingId,
        String bookingReference,
        Long eventId,
        String eventTitle,
        String ticketTypeName,
        Ticket.Status status,
        Instant cancelledAt
) {
}
