package com.hoppr.backend.event.dto;

import java.time.Instant;

import com.hoppr.backend.event.entity.Event;

public record EventSummaryResponse(
        Long id,
        String title,
        String venue,
        String city,
        Instant startTime,
        Instant endTime,
        Event.Status status,
        CategoryResponse category
) {
    public static EventSummaryResponse from(Event event) {
        return new EventSummaryResponse(
                event.getId(),
                event.getTitle(),
                event.getVenue(),
                event.getCity(),
                event.getStartTime(),
                event.getEndTime(),
                event.getStatus(),
                CategoryResponse.from(event.getCategory())
        );
    }
}
