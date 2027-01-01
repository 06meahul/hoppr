package com.hoppr.backend.event.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.hoppr.backend.booking.entity.Booking;
import com.hoppr.backend.booking.repository.BookingRepository;
import com.hoppr.backend.event.dto.CreateEventRequest;
import com.hoppr.backend.event.dto.EventResponse;
import com.hoppr.backend.event.dto.EventSummaryResponse;
import com.hoppr.backend.event.dto.TicketTypeRequest;
import com.hoppr.backend.event.dto.TicketTypeResponse;
import com.hoppr.backend.event.dto.UpdateEventRequest;
import com.hoppr.backend.event.entity.Event;
import com.hoppr.backend.event.entity.EventCategory;
import com.hoppr.backend.event.entity.TicketType;
import com.hoppr.backend.event.repository.EventCategoryRepository;
import com.hoppr.backend.event.repository.EventRepository;
import com.hoppr.backend.event.repository.TicketTypeRepository;
import com.hoppr.backend.ticket.entity.Ticket;
import com.hoppr.backend.ticket.repository.TicketRepository;
import com.hoppr.backend.user.dto.UserProfileResponse;
import com.hoppr.backend.user.entity.User;
import com.hoppr.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class EventService {

    private static final int MAX_PAGE_SIZE = 50;

    private final EventRepository eventRepository;
    private final EventCategoryRepository categoryRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    // Cross-module boundary: resolve user info via UserService, never UserRepository directly.
    private final UserService userService;

    @Transactional(readOnly = true)
    public Page<EventSummaryResponse> searchPublishedEvents(
            String city,
            Long categoryId,
            String query,
            Instant from,
            Instant to,
            Pageable pageable  
    ) {
        // Cap page size to avoid unbounded queries and default sort to upcoming events first.
        int size = Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE);
        Sort sort = pageable.getSort().isSorted() ? pageable.getSort() : Sort.by(Sort.Direction.ASC, "startTime");
        Pageable safePageable = PageRequest.of(pageable.getPageNumber(), size, sort);
        // Pageable is an Interface (you cannot write new Pageable()).
        // PageRequest is the concrete Class that implements Pageable.

        String normalizedCity = (city == null || city.isBlank()) ? null : city.trim();
        String normalizedQuery = (query == null || query.isBlank()) ? null : query.trim();

        return eventRepository.searchEvents(
                Event.Status.PUBLISHED,
                normalizedCity,
                categoryId,
                normalizedQuery,
                from,
                to,
                safePageable
        ).map(EventSummaryResponse::from);   // we can use .map(event -> EventSummaryResponse.from(event)) , "from" we built this inside DTO
    }

    @Transactional(readOnly = true)
    public EventResponse getEventById(Long eventId, String callerEmail) {
        Event event = findEventOrThrow(eventId);

        // Hide DRAFT/CANCELLED/COMPLETED events from anonymous users and non-owners (404, not 403, to avoid leaking existence).
        if (event.getStatus() != Event.Status.PUBLISHED) {
            if (callerEmail == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
            }
            UserProfileResponse caller = userService.getCurrentUserProfile(callerEmail);
            boolean isAdmin = caller.role() == User.Role.ADMIN;
            boolean isOwner = event.getOrganizerId().equals(caller.id());
            if (!isAdmin && !isOwner) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
            }
        }

        return toEventResponse(event);
    }

    @Transactional(readOnly = true)
    public List<EventSummaryResponse> listMyEvents(String callerEmail) {
        UserProfileResponse caller = userService.getCurrentUserProfile(callerEmail);
        return eventRepository.findByOrganizerIdOrderByStartTimeDesc(caller.id())
                .stream()
                .map(EventSummaryResponse::from)
                .toList();
    }

    @Transactional
    public EventResponse createEvent(CreateEventRequest request, String callerEmail) {
        validateSchedule(request.startTime(), request.endTime(), request.salesStart(), request.salesEnd());

        UserProfileResponse organizer = userService.getCurrentUserProfile(callerEmail);
        EventCategory category = findCategoryOrThrow(request.categoryId());

        // Never trust client-supplied organizerId or status; always start as DRAFT.
        Event event = new Event();
        event.setOrganizerId(organizer.id());
        event.setCategory(category);
        event.setTitle(request.title().trim());
        event.setDescription(request.description());
        event.setVenue(request.venue().trim());
        event.setCity(request.city().trim());
        event.setStartTime(request.startTime());
        event.setEndTime(request.endTime());
        event.setSalesStart(request.salesStart());
        event.setSalesEnd(request.salesEnd());
        event.setStatus(Event.Status.DRAFT);

        Event savedEvent = eventRepository.save(event);
        return EventResponse.from(savedEvent, new ArrayList<>());  //list.off -> makes new empty arraylist 
    }

    @Transactional
    public EventResponse updateEvent(Long eventId, UpdateEventRequest request, String callerEmail) {
        Event event = findEventOrThrow(eventId);
        verifyOwnerOrAdmin(event, callerEmail);
        validateSchedule(request.startTime(), request.endTime(), request.salesStart(), request.salesEnd());

        EventCategory category = findCategoryOrThrow(request.categoryId());
        event.setCategory(category);
        event.setTitle(request.title().trim());
        event.setDescription(request.description());
        event.setVenue(request.venue().trim());
        event.setCity(request.city().trim());
        event.setStartTime(request.startTime());
        event.setEndTime(request.endTime());
        event.setSalesStart(request.salesStart());
        event.setSalesEnd(request.salesEnd());

        return toEventResponse(eventRepository.save(event));
    }

    @Transactional
    public EventResponse publishEvent(Long eventId, String callerEmail) {
        Event event = findEventOrThrow(eventId);
        verifyOwnerOrAdmin(event, callerEmail);

        if (event.getStatus() != Event.Status.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only DRAFT events can be published");
        }
        // Require at least one ticket type so every published event is bookable in Slice 4.
        if (!ticketTypeRepository.existsByEventId(eventId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Add at least one ticket type before publishing this event");
        }

        event.setStatus(Event.Status.PUBLISHED);
        return toEventResponse(eventRepository.save(event));
    }

    @Transactional
    public EventResponse cancelEvent(Long eventId, String callerEmail) {
        Event event = findEventOrThrow(eventId);
        verifyOwnerOrAdmin(event, callerEmail);

        if (event.getStatus() == Event.Status.CANCELLED) {
            return toEventResponse(event);
        }
        if (event.getStatus() == Event.Status.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Completed events cannot be cancelled");
        }

        event.setStatus(Event.Status.CANCELLED);
        eventRepository.save(event);

        List<Booking> activeBookings = bookingRepository.findByEventIdAndStatusIn(
                eventId,
                List.of(Booking.Status.PENDING_PAYMENT, Booking.Status.CONFIRMED, Booking.Status.PARTIALLY_CANCELLED)
        );
        Instant now = Instant.now();

        for (Booking booking : activeBookings) {
            booking.setStatus(Booking.Status.CANCELLED);
            bookingRepository.save(booking);

            List<Ticket> tickets = ticketRepository.findByBookingItemBookingId(booking.getId());
            for (Ticket ticket : tickets) {
                if (ticket.getStatus() == Ticket.Status.ACTIVE) {
                    ticket.setStatus(Ticket.Status.CANCELLED);
                    ticket.setCancelledAt(now);
                    ticketRepository.save(ticket);
                }
            }
        }

        List<TicketType> ticketTypes = ticketTypeRepository.findByEventIdOrderByPriceAsc(eventId);
        for (TicketType ticketType : ticketTypes) {
            ticketType.setReservedQuantity(0);
            ticketType.setSoldQuantity(0);
            ticketTypeRepository.save(ticketType);
        }

        return toEventResponse(event);
    }

    @Transactional
    public TicketTypeResponse addTicketType(Long eventId, TicketTypeRequest request, String callerEmail) {
        Event event = findEventOrThrow(eventId);
        verifyOwnerOrAdmin(event, callerEmail);

        TicketType ticketType = new TicketType();
        ticketType.setEvent(event);
        ticketType.setName(request.name().trim());
        ticketType.setPrice(request.price());
        ticketType.setTotalQuantity(request.totalQuantity());
        ticketType.setReservedQuantity(0);
        ticketType.setSoldQuantity(0);

        return TicketTypeResponse.from(ticketTypeRepository.save(ticketType));
    }

    @Transactional
    public TicketTypeResponse updateTicketType(
            Long eventId,
            Long ticketTypeId,
            TicketTypeRequest request,
            String callerEmail
    ) {
        Event event = findEventOrThrow(eventId);
        verifyOwnerOrAdmin(event, callerEmail);

        TicketType ticketType = ticketTypeRepository.findByIdAndEventId(ticketTypeId, eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket type not found"));

        // Preserve DB capacity invariant: reserved + sold <= total.
        int committed = ticketType.getReservedQuantity() + ticketType.getSoldQuantity();
        if (request.totalQuantity() < committed) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Total quantity cannot be less than reserved + sold (" + committed + ")"
            );
        }

        ticketType.setName(request.name().trim());
        ticketType.setPrice(request.price());
        ticketType.setTotalQuantity(request.totalQuantity());

        return TicketTypeResponse.from(ticketTypeRepository.save(ticketType));
    }

    private Event findEventOrThrow(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }

    private EventCategory findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
    }

    private void verifyOwnerOrAdmin(Event event, String callerEmail) {
        UserProfileResponse caller = userService.getCurrentUserProfile(callerEmail);
        boolean isAdmin = caller.role() == User.Role.ADMIN;
        boolean isOwner = event.getOrganizerId().equals(caller.id());
        if (!isAdmin && !isOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have permission to modify this event");
        }
    }

    private void validateSchedule(Instant startTime, Instant endTime, Instant salesStart, Instant salesEnd) {
        if (!endTime.isAfter(startTime)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event end time must be after start time");
        }
        if (!salesEnd.isAfter(salesStart)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sales end time must be after sales start time");
        }
        if (salesEnd.isAfter(endTime)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sales end time cannot be after event end time");
        }
    }

    private EventResponse toEventResponse(Event event) {
        List<TicketTypeResponse> ticketTypes = ticketTypeRepository.findByEventIdOrderByPriceAsc(event.getId())
                .stream()
                .map(TicketTypeResponse::from)
                .toList();
        return EventResponse.from(event, ticketTypes);
    }
}
