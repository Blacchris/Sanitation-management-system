package com.sanitation.management.service_request.dto;

import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.entity.ServiceType;

import com.sanitation.management.review.dto.ReviewResponseDto;
import com.sanitation.management.service_request.entity.RejectedBy;

import java.time.LocalDateTime;

/** Full customer-facing view of one request. No customer, administrator or internal ids beyond the request itself. */
public record CustomerRequestDetail(
        Long id,
        ServiceType serviceType,
        String description,
        Long districtId,
        String districtName,
        Long regionId,
        String regionName,
        String address,
        LocalDateTime preferredDate,
        ServiceRequestStatus requestStatus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime decidedAt,
        String rejectionReason,
        RejectedBy rejectedBy,
        LocalDateTime completedAt,
        boolean paid,
        // The customer's own review of this service, or null (only a COMPLETED request can have one)
        ReviewResponseDto review
) {
}
