package com.ticketbooking.service;

import com.ticketbooking.entity.User;
import com.ticketbooking.exception.ResourceNotFoundException;
import com.ticketbooking.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminUsername;

    public UserService(UserRepository users, PasswordEncoder encoder,
            @Value("${booking.admin.username:}") String adminUsername) {
        this.users = users;
        this.encoder = encoder;
        this.adminUsername = adminUsername;
    }

    // NEW: Validate registrations and persist a password hash instead of the submitted password.
    public User createUser(User request) {
        String email = request.getEmail();
        String password = request.getPassword();
        if (request.getName() == null || request.getName().isBlank() || email == null
                || !email.strip().matches("[^\\s@]+@[^\\s@]+")
                || password == null || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Provide a name, email and password of at least 8 characters and at most 72 bytes");
        }
        email = email.strip().toLowerCase(Locale.ROOT);
        if (adminUsername.equalsIgnoreCase(email) || users.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalStateException("Email is already registered");
        }
        return users.save(new User(request.getName().strip(), email, encoder.encode(password)));
    }

    public Long getAuthenticatedId(Principal principal) {
        return users.findByEmailIgnoreCase(principal.getName()).map(User::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
    }
}
