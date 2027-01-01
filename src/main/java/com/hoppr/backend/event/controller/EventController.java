package com.hoppr.backend.event.controller;

import java.time.Instant;
import java.util.List;

import com.hoppr.backend.event.dto.CreateEventRequest;
import com.hoppr.backend.event.dto.EventResponse;
import com.hoppr.backend.event.dto.EventSummaryResponse;
import com.hoppr.backend.event.dto.TicketTypeRequest;
import com.hoppr.backend.event.dto.TicketTypeResponse;
import com.hoppr.backend.event.dto.UpdateEventRequest;
import com.hoppr.backend.event.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    // Public search with optional filters + Spring Pageable (defaults to 10 items per page).
    @GetMapping
    public Page<EventSummaryResponse> searchEvents(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @PageableDefault(size = 10) Pageable pageable
    ) {
        return eventService.searchPublishedEvents(city, categoryId, query, from, to, pageable);
    }

    // Defined before /{id} conceptually (and distinct path) so /mine is never treated as an ID.
    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public List<EventSummaryResponse> listMyEvents(Authentication authentication) {
        return eventService.listMyEvents(authentication.getName());
    }

    // Authentication may be null on public GET; service enforces DRAFT visibility.
    @GetMapping("/{id}")
    public EventResponse getEventById(@PathVariable Long id, Authentication authentication) {
        String callerEmail = authentication != null ? authentication.getName() : null;
        return eventService.getEventById(id, callerEmail);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(
            @Valid @RequestBody CreateEventRequest request,
            Authentication authentication
    ) {
        return eventService.createEvent(request, authentication.getName());
    }

    // Ownership (owner ORGANIZER or ADMIN) is verified inside EventService.
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public EventResponse updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEventRequest request,
            Authentication authentication
    ) {
        return eventService.updateEvent(id, request, authentication.getName());
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public EventResponse publishEvent(@PathVariable Long id, Authentication authentication) {
        return eventService.publishEvent(id, authentication.getName());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public EventResponse cancelEvent(@PathVariable Long id, Authentication authentication) {
        return eventService.cancelEvent(id, authentication.getName());
    }

    // Nested under /api/events/{eventId} because ticket types belong strictly to an event.
    @PostMapping("/{eventId}/ticket-types")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketTypeResponse addTicketType(
            @PathVariable Long eventId,
            @Valid @RequestBody TicketTypeRequest request,
            Authentication authentication
    ) {
        return eventService.addTicketType(eventId, request, authentication.getName());
    }

    @PutMapping("/{eventId}/ticket-types/{ticketTypeId}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public TicketTypeResponse updateTicketType(
            @PathVariable Long eventId,
            @PathVariable Long ticketTypeId,
            @Valid @RequestBody TicketTypeRequest request,
            Authentication authentication
    ) {
        return eventService.updateTicketType(eventId, ticketTypeId, request, authentication.getName());
    }
}
