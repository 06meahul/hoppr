package com.hoppr.backend.booking.scheduler;

import com.hoppr.backend.booking.entity.Booking;
import com.hoppr.backend.booking.entity.BookingItem;
import com.hoppr.backend.booking.repository.BookingItemRepository;
import com.hoppr.backend.booking.repository.BookingRepository;
import com.hoppr.backend.event.entity.TicketType;
import com.hoppr.backend.event.repository.TicketTypeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationExpiryScheduler {

    private final BookingRepository bookingRepository;
    private final BookingItemRepository bookingItemRepository;
    private final TicketTypeRepository ticketTypeRepository;

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void expireOverdueReservations() {
        Instant now = Instant.now();
        List<Booking> overdueBookings = bookingRepository
                .findByStatusAndReservedUntilBefore(Booking.Status.PENDING_PAYMENT, now);

        for (Booking candidate : overdueBookings) {
            Booking booking = bookingRepository.findByIdForUpdate(candidate.getId()).orElse(null);
            if (booking == null
                    || booking.getStatus() != Booking.Status.PENDING_PAYMENT
                    || !booking.getReservedUntil().isBefore(now)) {
                continue;
            }

            List<BookingItem> items = bookingItemRepository.findByBookingId(booking.getId()).stream()
                    .sorted(Comparator.comparing(item -> item.getTicketType().getId()))
                    .toList();

            for (BookingItem item : items) {
                TicketType ticketType = ticketTypeRepository
                        .findByIdForUpdate(item.getTicketType().getId())
                        .orElseThrow();
                ticketType.setReservedQuantity(
                        Math.max(0, ticketType.getReservedQuantity() - item.getQuantity())
                );
                ticketTypeRepository.save(ticketType);
            }

            booking.setStatus(Booking.Status.EXPIRED);
            bookingRepository.save(booking);
            log.info("Expired overdue booking {}", booking.getBookingReference());
        }
    }
}
