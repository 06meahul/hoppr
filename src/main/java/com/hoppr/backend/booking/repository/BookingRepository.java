package com.hoppr.backend.booking.repository;

import com.hoppr.backend.booking.entity.Booking;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    
    List<Booking> findByCustomerEmailOrderByCreatedAtDesc(String email);

}
