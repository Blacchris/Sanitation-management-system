package com.sanitation.management.service_request.entity;


import com.sanitation.management.admin.entity.Administrator;
import com.sanitation.management.customer.entity.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table
@Builder
public class ServiceRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name ="service_request_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customerId;

    @Enumerated(EnumType.STRING)
    @Column(name="service_type", nullable = false)
    private ServiceType serviceType;

    @Column(name = "description", length = 50)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "district_id", nullable = false)
    private GhanaDistrict districtId;

    @Column(name = "address", nullable = false,length = 50)
    private String address;

    @Column(name="preferred_date", nullable = false)
    private LocalDateTime preferredDate;

    @Column(name = "service_request_status", nullable = false)
    @Enumerated(EnumType.STRING)
   private ServiceRequestStatus serviceRequestStatus = ServiceRequestStatus.AWAITING_CUSTOMER_RESPONSE;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "administrator_Id")
    private Administrator decidedByAdminId;

    @Column(name = "decided_at", nullable = false)
    private LocalDateTime decidedAt;

    @Column(name = "rejection_reason" )
    private String rejectionReason;

    @Column(name="completed_at")
    private LocalDateTime completedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

}
