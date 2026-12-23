package com.hoppr.backend.event.repository;

import java.util.List;
import java.util.Optional;

import com.hoppr.backend.event.entity.TicketType;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketTypeRepository extends JpaRepository<TicketType, Long> {

    List<TicketType> findByEventIdOrderByPriceAsc(Long eventId);

    Optional<TicketType> findByIdAndEventId(Long id, Long eventId);

    boolean existsByEventId(Long eventId);

    // pessimistic locking , denying last ticket to be served to buy to multiple person
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TicketType t WHERE t.id = :id")
    Optional<TicketType> findByIdForUpdate(@Param("id") Long id);
}
