package com.sanitation.management.service_request.dto;

import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.entity.ServiceType;

import java.time.LocalDateTime;

/** One row of the customer's "My Requests" list. Contains nothing administrative. */
public record CustomerRequestSummary(
        Long id,
        ServiceType serviceType,
        ServiceRequestStatus requestStatus,
        LocalDateTime preferredDate,
        LocalDateTime createdAt,
        String districtName,
        String regionName,
        String address
) {
}
