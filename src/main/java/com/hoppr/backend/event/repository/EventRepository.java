package com.hoppr.backend.event.repository;

import java.time.Instant;
import java.util.List;

import com.hoppr.backend.event.entity.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByOrganizerIdOrderByStartTimeDesc(Long organizerId);

    @Query("""
            SELECT e FROM Event e
            WHERE e.status = :status
              AND (:city IS NULL OR LOWER(e.city) = LOWER(:city))
              AND (:categoryId IS NULL OR e.category.id = :categoryId)
              AND (:query IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.venue) LIKE LOWER(CONCAT('%', :query, '%')))
              AND (:from IS NULL OR e.startTime >= :from)
              AND (:to IS NULL OR e.startTime <= :to)
            """)
    Page<Event> searchEvents(
            @Param("status") Event.Status status,
            @Param("city") String city,
            @Param("categoryId") Long categoryId,
            @Param("query") String query,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );
}
