package com.hoppr.backend.payment.service;

import com.hoppr.backend.booking.entity.Booking;
import com.hoppr.backend.booking.entity.BookingItem;
import com.hoppr.backend.booking.repository.BookingItemRepository;
import com.hoppr.backend.booking.repository.BookingRepository;
import com.hoppr.backend.event.entity.TicketType;
import com.hoppr.backend.event.repository.TicketTypeRepository;
import com.hoppr.backend.payment.dto.CreatePaymentRequest;
import com.hoppr.backend.payment.dto.PaymentResponse;
import com.hoppr.backend.payment.entity.Payment;
import com.hoppr.backend.payment.repository.PaymentRepository;
import com.hoppr.backend.ticket.dto.TicketResponse;
import com.hoppr.backend.ticket.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final BookingItemRepository bookingItemRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final TicketService ticketService;

    @Transactional
    public PaymentResponse processPayment(CreatePaymentRequest request, String customerEmail) {
        Booking booking = bookingRepository.findByIdForUpdate(request.bookingId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));

        if (!booking.getCustomer().getEmail().equals(customerEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this booking");
        }

        if (booking.getStatus() != Booking.Status.PENDING_PAYMENT) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking is not pending payment (current status: " + booking.getStatus() + ")"
            );
        }

        Instant now = Instant.now();
        if (!now.isBefore(booking.getReservedUntil())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking reservation has expired");
        }

        Payment.Status outcome = resolveOutcome(request.simulateResult());

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(booking.getTotalAmount());
        payment.setStatus(outcome);
        Payment savedPayment = paymentRepository.save(payment);

        if (outcome == Payment.Status.FAILED) {
            return new PaymentResponse(
                    savedPayment.getId(),
                    booking.getId(),
                    booking.getBookingReference(),
                    savedPayment.getAmount(),
                    savedPayment.getStatus(),
                    booking.getStatus(),
                    savedPayment.getCreatedAt(),
                    List.of()
            );
        }

        List<BookingItem> items = new ArrayList<>(bookingItemRepository.findByBookingId(booking.getId()));
        items.sort(Comparator.comparing(item -> item.getTicketType().getId()));

        for (BookingItem item : items) {
            TicketType ticketType = ticketTypeRepository.findByIdForUpdate(item.getTicketType().getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Ticket type not found: " + item.getTicketType().getId()
                    ));

            ticketType.setReservedQuantity(ticketType.getReservedQuantity() - item.getQuantity());
            ticketType.setSoldQuantity(ticketType.getSoldQuantity() + item.getQuantity());
        }

        booking.setStatus(Booking.Status.CONFIRMED);
        List<TicketResponse> issuedTickets = ticketService.issueTicketsForBooking(items);

        return new PaymentResponse(
                savedPayment.getId(),
                booking.getId(),
                booking.getBookingReference(),
                savedPayment.getAmount(),
                savedPayment.getStatus(),
                booking.getStatus(),
                savedPayment.getCreatedAt(),
                issuedTickets
        );
    }

    private Payment.Status resolveOutcome(String simulateResult) {
        if (simulateResult == null || simulateResult.isBlank()) {
            return ThreadLocalRandom.current().nextInt(100) < 80
                    ? Payment.Status.SUCCESS
                    : Payment.Status.FAILED;
        }

        return switch (simulateResult.trim().toUpperCase()) {
            case "SUCCESS" -> Payment.Status.SUCCESS;
            case "FAILURE" -> Payment.Status.FAILED;
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid simulateResult value. Allowed values: SUCCESS, FAILURE"
            );
        };
    }
}
