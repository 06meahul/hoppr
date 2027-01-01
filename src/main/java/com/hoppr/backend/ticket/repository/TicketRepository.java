package com.hoppr.backend.ticket.repository;

import com.hoppr.backend.ticket.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByBookingItemBookingId(Long bookingId);

    List<Ticket> findByBookingItemBookingCustomerEmailOrderByIdDesc(String email);

    boolean existsByBookingItemBookingIdAndStatus(Long bookingId, Ticket.Status status);
}
