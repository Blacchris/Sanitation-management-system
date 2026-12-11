package com.sanitation.management.notification.entity;


import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import com.sanitation.management.service_request.entity.ServiceRequest;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;


@Entity
@Table(
        name = "notification"
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)   // Hibernate needs a no-arg constructor to instantiate the entity
@AllArgsConstructor
@Getter
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_request_id", nullable = false)
    private ServiceRequest serviceRequest;

    // Optional: e.g. a COLLECTION_COMPLETED notification can exist before any quotation/payment is relevant.
    // ManyToOne (not OneToOne): one quotation can legitimately have several notifications over its life.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_quotation_id")
    private ServiceQuotation serviceQuotation;

    // Optional: no payment exists yet when the service is marked completed.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    // STRING, not the default ORDINAL: inserting an enum value later must not silently re-label old rows.
    @Enumerated(EnumType.STRING)
    @Column(name = "notification_status", nullable = false, length = 40)
    private NotificationStatus notificationStatus;

    @Column(name = "title", columnDefinition = "TEXT", nullable = false)
    private String title;

    @Column(name = "message", columnDefinition = "TEXT", nullable = false)
    private String message;

    @Setter
    @Column(name = "read_at")
    private LocalDateTime readAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createAt;

}
