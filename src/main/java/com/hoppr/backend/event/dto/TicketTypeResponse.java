package com.hoppr.backend.event.dto;

import java.math.BigDecimal;

import com.hoppr.backend.event.entity.TicketType;

public record TicketTypeResponse(
        Long id,
        String name,
        BigDecimal price,
        int totalQuantity,
        int reservedQuantity,
        int soldQuantity,
        int availableQuantity
) {
    public static TicketTypeResponse from(TicketType ticketType) {
        return new TicketTypeResponse(
                ticketType.getId(),
                ticketType.getName(),
                ticketType.getPrice(),
                ticketType.getTotalQuantity(),
                ticketType.getReservedQuantity(),
                ticketType.getSoldQuantity(),
                ticketType.getAvailableQuantity()
        );
    }
}
