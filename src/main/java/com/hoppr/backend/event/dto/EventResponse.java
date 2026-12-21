package com.hoppr.backend.event.dto;

import java.time.Instant;
import java.util.List;

import com.hoppr.backend.event.entity.Event;

public record EventResponse(
        Long id,
        Long organizerId,
        CategoryResponse category,
        String title,
        String description,
        String venue,
        String city,
        Instant startTime,
        Instant endTime,
        Instant salesStart,
        Instant salesEnd,
        Event.Status status,
        List<TicketTypeResponse> ticketTypes
) {
    public static EventResponse from(Event event, List<TicketTypeResponse> ticketTypes) {
        return new EventResponse(
                event.getId(),
                event.getOrganizerId(),
                CategoryResponse.from(event.getCategory()),
                event.getTitle(),
                event.getDescription(),
                event.getVenue(),
                event.getCity(),
                event.getStartTime(),
                event.getEndTime(),
                event.getSalesStart(),
                event.getSalesEnd(),
                event.getStatus(),
                ticketTypes
        );
    }
}
