package com.hoppr.backend.payment.dto;

import jakarta.validation.constraints.NotNull;

public record CreatePaymentRequest(
        @NotNull(message = "bookingId is required")
        Long bookingId,
        String simulateResult
) {
}
