package com.sanitation.management.customer.entity;

import com.sanitation.management.auth.entity.DeliveryStatus;
import com.sanitation.management.customer.entity.Customer;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A new email or phone number waiting for the customer to prove they own it. The customer's real contact stays unchanged until then. */
@Entity
@Table(
        name = "pending_contact_change",
        uniqueConstraints = @UniqueConstraint(name = "uk_pending_contact_change", columnNames = {"customer_id", "contact_type"})
)
@Getter
@Setter
@NoArgsConstructor
public class PendingContactChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "contact_type", nullable = false, length = 10)
    private ContactType contactType;

    @Column(name = "new_value", nullable = false, length = 255)
    private String newValue;

    @Column(name = "otp_ciphertext", nullable = false, length = 64)
    private byte[] otpCiphertext;

    @Column(name = "otp_nonce", nullable = false, length = 16)
    private byte[] otpNonce;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "attempts", nullable = false)
    private int attempts = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 10)
    private DeliveryStatus deliveryStatus = DeliveryStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public void resetDeliveryState() {
        this.deliveryStatus = DeliveryStatus.PENDING;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}
