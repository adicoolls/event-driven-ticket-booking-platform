package com.ticketbooking.service;

import com.ticketbooking.entity.Seat;
import com.ticketbooking.exception.ResourceNotFoundException;
import com.ticketbooking.repository.SeatRepository;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeatLockService {
    // NEW: Compare and delete in one Redis operation so a newer hold survives.
    private static final DefaultRedisScript<Long> RELEASE = new DefaultRedisScript<>("""
            if redis.call('get', KEYS[1]) == ARGV[1] then
                return redis.call('del', KEYS[1])
            end
            return 0
            """, Long.class);

    private final RedisTemplate<String, String> redisTemplate;
    private final SeatRepository seats;

    public SeatLockService(RedisTemplate<String, String> redisTemplate, SeatRepository seats) {
        this.redisTemplate = redisTemplate;
        this.seats = seats;
    }

    // NEW: Check inventory under the same row lock used by booking creation.
    @Transactional
    public String lockSeat(Long seatId, Long userId) {
        Seat seat = seats.findByIdForUpdate(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found"));
        if (seat.isBooked() || seat.getEvent() == null) {
            throw new IllegalStateException("Seat is unavailable");
        }
        String token = userId + ":" + UUID.randomUUID();
        Boolean locked = redisTemplate.opsForValue()
                .setIfAbsent(key(seatId), token, Duration.ofMinutes(5));
        return Boolean.TRUE.equals(locked) ? token : null;
    }

    // NEW: Bind a hold to both the token and the booking user.
    public boolean isLockOwner(Long seatId, Long userId, String token) {
        return token != null && token.startsWith(userId + ":")
                && token.equals(redisTemplate.opsForValue().get(key(seatId)));
    }

    public boolean releaseLock(Long seatId, String token) {
        return token != null && Long.valueOf(1).equals(redisTemplate.execute(RELEASE, List.of(key(seatId)), token));
    }

    private String key(Long seatId) {
        return "seat:lock:" + seatId;
    }
}
