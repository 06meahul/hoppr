package com.hoppr.backend.event.dto;

import com.hoppr.backend.event.entity.EventCategory;

public record CategoryResponse(
        Long id,
        String name
) {
    public static CategoryResponse from(EventCategory category) {
        return new CategoryResponse(category.getId(), category.getName());
    }
}
