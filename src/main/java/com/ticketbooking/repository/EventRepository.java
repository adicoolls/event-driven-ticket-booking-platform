package com.ticketbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ticketbooking.entity.Event;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
//import java.util.List;



public interface EventRepository extends JpaRepository<Event,Long> {
    @Modifying 
    @Query("""
            UPDATE Event e 
            SET e.availableSeats = e.availableSeats - 1
            WHERE e.id = :eventId
             AND e.availableSeats > 0
            """)int decrementAvailableSeats( @Param("eventId") Long eventId);
}
// parat baghu