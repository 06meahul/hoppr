package com.hoppr.backend.booking.repository;

import com.hoppr.backend.booking.entity.BookingItem;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingItemRepository extends JpaRepository<BookingItem, Long> {

    List<BookingItem> findByBookingId(Long bookingId);
}
