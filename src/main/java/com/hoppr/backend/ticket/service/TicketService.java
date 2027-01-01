package com.hoppr.backend.ticket.service;

import com.hoppr.backend.booking.entity.Booking;
import com.hoppr.backend.booking.entity.BookingItem;
import com.hoppr.backend.booking.repository.BookingRepository;
import com.hoppr.backend.event.entity.TicketType;
import com.hoppr.backend.event.repository.TicketTypeRepository;
import com.hoppr.backend.ticket.dto.TicketResponse;
import com.hoppr.backend.ticket.entity.Ticket;
import com.hoppr.backend.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final BookingRepository bookingRepository;
    private final TicketTypeRepository ticketTypeRepository;

    @Transactional
    public List<TicketResponse> issueTicketsForBooking(List<BookingItem> items) {
        List<Ticket> ticketsToSave = new ArrayList<>();

        for (BookingItem item : items) {
            for (int i = 0; i < item.getQuantity(); i++) {
                Ticket ticket = new Ticket();
                ticket.setTicketNumber(generateTicketNumber());
                ticket.setBookingItem(item);
                ticket.setStatus(Ticket.Status.ACTIVE);
                ticketsToSave.add(ticket);
            }
        }

        return ticketRepository.saveAll(ticketsToSave).stream()
                .map(this::toTicketResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> listMyTickets(String customerEmail) {
        return ticketRepository.findByBookingItemBookingCustomerEmailOrderByIdDesc(customerEmail).stream()
                .map(this::toTicketResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> listTicketsForBooking(Long bookingId, String customerEmail, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));

        if (!isAdmin && !booking.getCustomer().getEmail().equals(customerEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this booking's tickets");
        }

        return ticketRepository.findByBookingItemBookingId(bookingId).stream()
                .map(this::toTicketResponse)
                .toList();
    }

    @Transactional
    public TicketResponse cancelTicket(Long ticketId, String callerEmail, boolean isAdmin) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));

        Booking booking = ticket.getBookingItem().getBooking();
        if (!isAdmin && !booking.getCustomer().getEmail().equals(callerEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have permission to cancel this ticket");
        }

        if (ticket.getStatus() == Ticket.Status.CANCELLED) {
            return toTicketResponse(ticket);
        }

        Booking lockedBooking = bookingRepository.findByIdForUpdate(booking.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));

        TicketType ticketType = ticketTypeRepository
                .findByIdForUpdate(ticket.getBookingItem().getTicketType().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket type not found"));

        ticket.setStatus(Ticket.Status.CANCELLED);
        ticket.setCancelledAt(Instant.now());
        ticketRepository.save(ticket);

        ticketType.setSoldQuantity(Math.max(0, ticketType.getSoldQuantity() - 1));
        ticketTypeRepository.save(ticketType);

        boolean hasActiveTickets = ticketRepository
                .existsByBookingItemBookingIdAndStatus(lockedBooking.getId(), Ticket.Status.ACTIVE);
        lockedBooking.setStatus(hasActiveTickets ? Booking.Status.PARTIALLY_CANCELLED : Booking.Status.CANCELLED);
        bookingRepository.save(lockedBooking);

        return toTicketResponse(ticket);
    }

    private String generateTicketNumber() {
        return "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private TicketResponse toTicketResponse(Ticket ticket) {
        BookingItem item = ticket.getBookingItem();
        Booking booking = item.getBooking();

        return new TicketResponse(
                ticket.getId(),
                ticket.getTicketNumber(),
                booking.getId(),
                booking.getBookingReference(),
                booking.getEvent().getId(),
                booking.getEvent().getTitle(),
                item.getTicketType().getName(),
                ticket.getStatus(),
                ticket.getCancelledAt()
        );
    }
}
