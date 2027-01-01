package com.hoppr.backend.ticket.controller;

import com.hoppr.backend.ticket.dto.TicketResponse;
import com.hoppr.backend.ticket.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping("/api/tickets/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<TicketResponse> listMyTickets(Authentication authentication) {
        return ticketService.listMyTickets(authentication.getName());
    }

    @GetMapping("/api/bookings/{bookingId}/tickets")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public List<TicketResponse> listTicketsForBooking(@PathVariable Long bookingId, Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ticketService.listTicketsForBooking(bookingId, authentication.getName(), isAdmin);
    }

    @PostMapping("/api/tickets/{ticketId}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public TicketResponse cancelTicket(@PathVariable Long ticketId, Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ticketService.cancelTicket(ticketId, authentication.getName(), isAdmin);
    }
}
