package com.ticketbooking.repository;

import com.ticketbooking.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    // NEW: Resolve authenticated users and prevent duplicate registration by email.
    Optional<User> findByEmailIgnoreCase(String email);
}
