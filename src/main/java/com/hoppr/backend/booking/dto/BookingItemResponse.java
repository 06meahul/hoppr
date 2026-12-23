package com.hoppr.backend.booking.dto;

import java.math.BigDecimal;

public record BookingItemResponse(
        Long ticketTypeId,
        String ticketTypeName,
        int quantity,
        BigDecimal unitPrice
) {
}
