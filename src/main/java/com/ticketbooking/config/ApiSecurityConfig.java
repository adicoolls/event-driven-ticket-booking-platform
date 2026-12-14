package com.ticketbooking.config;

import com.ticketbooking.repository.UserRepository;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class ApiSecurityConfig {
    // NEW: Require authenticated ownership for checkout and an administrator for inventory changes.
    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(routes -> routes
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/users").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/events", "/api/events/**", "/api/seats", "/api/seats/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/events", "/api/seats").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/events/*/pricing").hasRole("ADMIN")
                        .requestMatchers("/api/bookings", "/api/bookings/**", "/api/payments", "/api/payments/**",
                                "/api/refunds/**", "/api/seat-locks/**").hasRole("CUSTOMER")
                        .anyRequest().denyAll())
                .httpBasic(Customizer.withDefaults())
                .build();
    }

    // NEW: Store customer passwords as BCrypt hashes and optionally configure an admin account.
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService apiUsers(UserRepository users,
            @Value("${booking.admin.username:}") String adminUsername,
            @Value("${booking.admin.password-hash:}") String adminPasswordHash) {
        return username -> {
            if (!adminUsername.isBlank() && adminUsername.equalsIgnoreCase(username)) {
                if (adminPasswordHash.isBlank()) {
                    throw new UsernameNotFoundException("Account unavailable");
                }
                return User.withUsername(adminUsername).password(adminPasswordHash).roles("ADMIN").build();
            }
            return users.findByEmailIgnoreCase(username)
                    .map(user -> User.withUsername(user.getEmail()).password(user.getPassword()).roles("CUSTOMER").build())
                    .orElseThrow(() -> new UsernameNotFoundException("Account unavailable"));
        };
    }
}
