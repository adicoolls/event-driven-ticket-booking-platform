
package com.ticketbooking.entity;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;

@Entity
// NEW: Scope checkout retries to an account and enforce uniqueness in the database.
@Table(name = "payments", uniqueConstraints = @UniqueConstraint(
        name = "uk_payment_user_retry", columnNames = {"user_id", "idempotency_key"}))
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private BigDecimal expectedAmount;
    private String currency;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private String gatewayPaymentId;

        // NEW: Enforce payment retry keys at the database boundary.
    @Column(name = "idempotency_key", length = 100)
    private String idempotencyKey;

    // NEW: Track durable checkout dispatch and leave legacy records distinguishable.
    private Boolean checkoutRequested;
    private Boolean dispatched;

    public boolean isCheckoutRequested() {
        return Boolean.TRUE.equals(checkoutRequested);
    }

    public void setCheckoutRequested(boolean checkoutRequested) {
        this.checkoutRequested = checkoutRequested;
    }

    public boolean isDispatched() {
        return Boolean.TRUE.equals(dispatched);
    }

    public void setDispatched(boolean dispatched) {
        this.dispatched = dispatched;
    }

    private Instant createdAt;
    private Instant updatedAt;

    // Required by JPA
    public Payment() {
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public BigDecimal getExpectedAmount() {
        return expectedAmount;
    }

    public void setExpectedAmount(BigDecimal expectedAmount) {
        this.expectedAmount = expectedAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public String getGatewayPaymentId() {
        return gatewayPaymentId;
    }

    public void setGatewayPaymentId(String gatewayPaymentId) {
        this.gatewayPaymentId = gatewayPaymentId;
    }

      public String getIdempotencyKey(){
        return idempotencyKey;
      }
     
      public void setIdempotencyKey( String idempotencyKey){
        this.idempotencyKey = idempotencyKey;
      }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}