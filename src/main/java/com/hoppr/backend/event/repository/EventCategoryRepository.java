package com.hoppr.backend.event.repository;

import java.util.Optional;

import com.hoppr.backend.event.entity.EventCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventCategoryRepository extends JpaRepository<EventCategory, Long> {

    boolean existsByNameIgnoreCase(String name);

    Optional<EventCategory> findByNameIgnoreCase(String name);
}
