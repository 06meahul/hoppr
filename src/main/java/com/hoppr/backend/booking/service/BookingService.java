package com.hoppr.backend.booking.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.hoppr.backend.booking.dto.BookingItemRequest;
import com.hoppr.backend.booking.dto.BookingItemResponse;
import com.hoppr.backend.booking.dto.BookingResponse;
import com.hoppr.backend.booking.dto.CreateBookingRequest;
import com.hoppr.backend.booking.entity.Booking;
import com.hoppr.backend.booking.entity.BookingItem;
import com.hoppr.backend.booking.repository.BookingItemRepository;
import com.hoppr.backend.booking.repository.BookingRepository;
import com.hoppr.backend.event.entity.Event;
import com.hoppr.backend.event.entity.TicketType;
import com.hoppr.backend.event.repository.EventRepository;
import com.hoppr.backend.event.repository.TicketTypeRepository;
import com.hoppr.backend.user.entity.User;
import com.hoppr.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class BookingService {

    private static final Duration RESERVATION_WINDOW = Duration.ofMinutes(10);

    private final BookingRepository bookingRepository;
    private final BookingItemRepository bookingItemRepository;
    private final EventRepository eventRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final UserRepository userRepository;

    @Transactional
    public BookingResponse createBooking(CreateBookingRequest request, String customerEmail) {
        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Event event = eventRepository.findById(request.eventId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        if (event.getStatus() != Event.Status.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Event is not open for booking");
        }

        Instant now = Instant.now();
        if (now.isBefore(event.getSalesStart()) || now.isAfter(event.getSalesEnd())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ticket sales window is closed for this event");
        }

        // Prevent duplicate ticketTypeIds in the same booking request
        Set<Long> seenTicketTypeIds = new HashSet<>();
        for (BookingItemRequest itemRequest : request.items()) {
            if (!seenTicketTypeIds.add(itemRequest.ticketTypeId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate ticketTypeId in booking request: " + itemRequest.ticketTypeId()
                );
            }
        }

        // Sort by ticketTypeId before locking to avoid deadlocks under concurrent bookings
        List<BookingItemRequest> sortedItems = new ArrayList<>(request.items());
        sortedItems.sort(Comparator.comparing(BookingItemRequest::ticketTypeId));

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<BookingItem> bookingItems = new ArrayList<>();

        for (BookingItemRequest itemRequest : sortedItems) {
            TicketType ticketType = ticketTypeRepository.findByIdForUpdate(itemRequest.ticketTypeId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Ticket type not found: " + itemRequest.ticketTypeId()
                    ));

            if (!ticketType.getEvent().getId().equals(event.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Ticket type " + ticketType.getId() + " does not belong to event " + event.getId()
                );
            }

            int available = ticketType.getTotalQuantity()
                    - ticketType.getReservedQuantity()
                    - ticketType.getSoldQuantity();

            if (itemRequest.quantity() > available) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Not enough tickets available for " + ticketType.getName()
                );
            }

            ticketType.setReservedQuantity(ticketType.getReservedQuantity() + itemRequest.quantity());

            BigDecimal lineTotal = ticketType.getPrice()
                    .multiply(BigDecimal.valueOf(itemRequest.quantity()));
            totalAmount = totalAmount.add(lineTotal);

            BookingItem bookingItem = new BookingItem();
            bookingItem.setTicketType(ticketType);
            bookingItem.setQuantity(itemRequest.quantity());
            bookingItem.setUnitPrice(ticketType.getPrice());
            bookingItems.add(bookingItem);
        }
        
        Booking booking = new Booking();
        booking.setBookingReference(generateBookingReference());
        booking.setCustomer(customer);
        booking.setEvent(event);
        booking.setStatus(Booking.Status.PENDING_PAYMENT);
        booking.setTotalAmount(totalAmount);
        booking.setReservedUntil(now.plus(RESERVATION_WINDOW));

        Booking savedBooking = bookingRepository.save(booking);

        for (BookingItem item : bookingItems) {
            item.setBooking(savedBooking);
        }
        List<BookingItem> savedItems = bookingItemRepository.saveAll(bookingItems);

        return toBookingResponse(savedBooking, savedItems);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listMyBookings(String customerEmail) {
        List<Booking> bookings = bookingRepository.findByCustomerEmailOrderByCreatedAtDesc(customerEmail);
        return bookings.stream()
                .map(booking -> {
                    List<BookingItem> items = bookingItemRepository.findByBookingId(booking.getId());
                    return toBookingResponse(booking, items);
                })
                .toList();
    }
    
    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long id, String customerEmail, boolean isAdmin) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));

        if (!isAdmin && !booking.getCustomer().getEmail().equals(customerEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this booking");
        }

        List<BookingItem> items = bookingItemRepository.findByBookingId(booking.getId());
        return toBookingResponse(booking, items);
    }

    private String generateBookingReference() {
        return "BKG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private BookingResponse toBookingResponse(Booking booking, List<BookingItem> items) {
        List<BookingItemResponse> itemResponses = items.stream()
                .map(item -> new BookingItemResponse(
                        item.getTicketType().getId(),
                        item.getTicketType().getName(),
                        item.getQuantity(),
                        item.getUnitPrice()
                ))
                .toList();

        return new BookingResponse(
                booking.getId(),
                booking.getBookingReference(),
                booking.getEvent().getId(),
                booking.getEvent().getTitle(),
                booking.getStatus(),
                booking.getTotalAmount(),
                booking.getReservedUntil(),
                booking.getCreatedAt(),
                itemResponses
        );
    }

    
}
