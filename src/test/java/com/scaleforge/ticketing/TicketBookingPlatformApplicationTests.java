package com.scaleforge.ticketing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.jayway.jsonpath.JsonPath;
import com.ticketbooking.Gateway.GatewayPaymentResponse;
import com.ticketbooking.Gateway.PaymentGatewayClient;
import com.ticketbooking.TicketBookingApplication;
import com.ticketbooking.entity.Booking;
import com.ticketbooking.repository.BookingRepository;
import com.ticketbooking.service.PaymentReconciliationService;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// NEW: Boot the real application against isolated persistence and mock the external clients.
@SpringBootTest(classes = TicketBookingApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:bookingtest;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.username=sa", "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.jpa.show-sql=false",
                "booking.admin.username=admin"
        })
class TicketBookingPlatformApplicationTests {
    // NEW: Build the test administrator hash from a fixture-only password.
    @org.springframework.test.context.DynamicPropertySource
    static void adminPassword(org.springframework.test.context.DynamicPropertyRegistry registry) {
        String hash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .encode("test-admin-password");
        registry.add("booking.admin.password-hash", () -> hash);
    }

    @LocalServerPort
    private int port;
    @Autowired
    private BookingRepository bookings;
    @Autowired
    private PaymentReconciliationService reconciliation;
    @MockitoBean(name = "redisTemplate")
    private RedisTemplate<String, String> redis;
    @MockitoBean
    private PaymentGatewayClient gateway;

    private final HttpClient client = HttpClient.newHttpClient();
    private final Map<String, String> holds = new ConcurrentHashMap<>();
    private String adminAuth;

    // NEW: Keep seat holds deterministic and give the fixture administrator a known login.
    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenAnswer(call -> holds.putIfAbsent(call.getArgument(0), call.getArgument(1)) == null);
        when(values.get(anyString())).thenAnswer(call -> holds.get(call.getArgument(0)));
        when(redis.execute(any(RedisScript.class), anyList(), anyString())).thenAnswer(call -> {
            List<String> keys = call.getArgument(1);
            return holds.remove(keys.getFirst(), call.getArgument(2)) ? 1L : 0L;
        });
        adminAuth = auth("admin", "test-admin-password");
    }

    // NEW: Exercise the normal routes, including a pending response, idempotent retry and paid cancellation.
    @Test
    void verifiesBeforeConfirmingAndRefundsPaidCancellation() throws Exception {
        Fixture fixture = reserve("buyer@example.test");
        call("PUT", "/api/events/" + fixture.eventId() + "/pricing",
                "{\"ticketPrice\":40,\"currency\":\"INR\"}", adminAuth, 200);
        when(gateway.processPayment(eq(fixture.bookingId()), eq(new BigDecimal("25.00")), eq("INR"), anyString()))
                .thenReturn(new GatewayPaymentResponse("payment-1", "PENDING", new BigDecimal("25.00"), "INR"));
        String checkout = "{\"bookingId\":" + fixture.bookingId() + ",\"idempotencyKey\":\"first-checkout\"}";
        String result = call("POST", "/api/payments", checkout, fixture.authorization(), 200);
        int paymentId = JsonPath.read(result, "$.paymentId");
        assertThat((String) JsonPath.read(result, "$.status")).isEqualTo("PENDING");
        assertThat((String) JsonPath.read(call("GET", "/api/bookings/" + fixture.bookingId(), null,
                fixture.authorization(), 200), "$.status")).isEqualTo("PENDING");

        when(gateway.getPaymentStatus("payment-1")).thenReturn(new GatewayPaymentResponse(
                "payment-1", "SUCCESS", new BigDecimal("25.00"), "INR"));
        String replay = call("POST", "/api/payments", checkout, fixture.authorization(), 200);
        assertThat((Integer) JsonPath.read(replay, "$.paymentId")).isEqualTo(paymentId);
        assertThat((String) JsonPath.read(replay, "$.status")).isEqualTo("SUCCESS");
        verify(gateway, times(1)).processPayment(eq(fixture.bookingId()), any(), eq("INR"), anyString());
        assertThat(bookings.findById(fixture.bookingId()).orElseThrow().getStatus()).isEqualTo("CONFIRMED");

        call("DELETE", "/api/bookings/" + fixture.bookingId(), null, fixture.authorization(), 200);
        reconciliation.reconcile();
        reconciliation.reconcile();
        String refunds = call("GET", "/api/refunds", null, fixture.authorization(), 200);
        List<String> statuses = JsonPath.read(refunds, "$[*].status");
        assertThat(statuses).containsExactly("SUCCESS");
        assertThat((Integer) JsonPath.read(call("GET", "/api/events/" + fixture.eventId(), null, null, 200),
                "$.availableSeats")).isEqualTo(1);
    }

    // NEW: Prove expiry releases inventory and booking endpoints enforce ownership.
    @Test
    void expiresAbandonedBookingAndHidesItFromOtherAccounts() throws Exception {
        Fixture fixture = reserve("owner@example.test");
        String other = register("other@example.test");
        call("GET", "/api/bookings/" + fixture.bookingId(), null, other, 404);
        call("DELETE", "/api/bookings/" + fixture.bookingId(), null, other, 404);
        Booking pending = bookings.findById(fixture.bookingId()).orElseThrow();
        pending.setExpiresAt(Instant.now().minusSeconds(1));
        bookings.save(pending);
        reconciliation.reconcile();
        assertThat(bookings.findById(fixture.bookingId()).orElseThrow().getStatus()).isEqualTo("CANCELLED");
        assertThat((Integer) JsonPath.read(call("GET", "/api/events/" + fixture.eventId(), null, null, 200),
                "$.availableSeats")).isEqualTo(1);
    }

    // NEW: A gateway mismatch leaves the booking pending, and a later success after cancellation is refunded.
    @Test
    void rejectsMismatchedPaymentAndRefundsLateSuccess() throws Exception {
        Fixture fixture = reserve("late@example.test");
        when(gateway.processPayment(eq(fixture.bookingId()), any(), eq("INR"), anyString()))
                .thenReturn(new GatewayPaymentResponse("payment-late", "SUCCESS", new BigDecimal("1.00"), "INR"))
                .thenReturn(new GatewayPaymentResponse("payment-late", "SUCCESS", new BigDecimal("25.00"), "INR"));
        String request = "{\"bookingId\":" + fixture.bookingId() + ",\"idempotencyKey\":\"late-checkout\"}";
        call("POST", "/api/payments", request, fixture.authorization(), 409);
        assertThat(bookings.findById(fixture.bookingId()).orElseThrow().getStatus()).isEqualTo("PENDING");

        call("DELETE", "/api/bookings/" + fixture.bookingId(), null, fixture.authorization(), 200);
        reconciliation.reconcile();
        reconciliation.reconcile();
        verify(gateway, times(2)).processPayment(eq(fixture.bookingId()), any(), eq("INR"), anyString());
        assertThat(bookings.findById(fixture.bookingId()).orElseThrow().getStatus()).isEqualTo("CANCELLED");
        List<String> statuses = JsonPath.read(call("GET", "/api/refunds", null, fixture.authorization(), 200), "$[*].status");
        assertThat(statuses).containsExactly("SUCCESS");
    }

    private Fixture reserve(String email) throws Exception {
        String authorization = register(email);
        String event = call("POST", "/api/events", """
                {"name":"Live show","location":"Hall","availableSeats":1,"ticketPrice":25,"currency":"INR"}
                """, adminAuth, 200);
        int eventId = JsonPath.read(event, "$.id");
        assertThat((Integer) JsonPath.read(event, "$.availableSeats")).isZero();
        String seat = call("POST", "/api/seats", "{\"seatNumber\":\"A1\",\"event\":{\"id\":" + eventId + "}}", adminAuth, 200);
        int seatId = JsonPath.read(seat, "$.id");
        call("POST", "/api/seats", "{\"seatNumber\":\"A2\",\"event\":{\"id\":" + eventId + "}}", adminAuth, 409);
        String route = "/api/seat-locks/" + seatId;
        call("POST", route, null, null, 401);
        String hold = call("POST", route, null, authorization, 200);
        call("POST", route, null, authorization, 409);
        String token = JsonPath.read(hold, "$.token");
        String request = "{\"eventId\":" + eventId + ",\"seatId\":" + seatId + ",\"token\":\"" + token + "\"}";
        String booking = call("POST", "/api/bookings", request, authorization, 200);
        call("POST", route, null, authorization, 409);
        int bookingId = JsonPath.read(booking, "$.id");
        return new Fixture(bookingId, eventId, authorization);
    }

    private String register(String email) throws Exception {
        String response = call("POST", "/api/users",
                "{\"name\":\"Test User\",\"email\":\"" + email + "\",\"password\":\"customer-password\"}", null, 200);
        assertThat(response).doesNotContain("password");
        return auth(email, "customer-password");
    }

    private static String auth(String username, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    private String call(String method, String route, String body, String authorization, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + route))
                .header("Content-Type", "application/json").timeout(Duration.ofSeconds(15))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s: %s", method, route, response.body()).isEqualTo(expected);
        return response.body();
    }

    private record Fixture(long bookingId, int eventId, String authorization) {
    }
}
