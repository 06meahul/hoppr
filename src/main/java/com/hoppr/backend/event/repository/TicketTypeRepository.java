package com.hoppr.backend.event.repository;

import java.util.List;
import java.util.Optional;

import com.hoppr.backend.event.entity.TicketType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketTypeRepository extends JpaRepository<TicketType, Long> {

    List<TicketType> findByEventIdOrderByPriceAsc(Long eventId);

    Optional<TicketType> findByIdAndEventId(Long id, Long eventId);

    boolean existsByEventId(Long eventId);
}
