package com.sanitation.management.notification.entity;


import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import com.sanitation.management.service_request.entity.ServiceRequest;
import jakarta.persistence.*;
import lombok.Builder;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;


@Entity
@Table(
        name = "notification"
)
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

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_quotation_id")
    private ServiceQuotation serviceQuotation;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @Column(name = "notification_status")
    private NotificationStatus notificationStatus;

    @Column(name = "title", columnDefinition = "TEXT", nullable = false)
    private String title;

    @Column(name = "message", columnDefinition = "TEXT", nullable = false)
    private String message;

    @Column(name = "read_at")
    private LocalDateTime read_at;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createAt;

}
