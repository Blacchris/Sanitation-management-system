package com.sanitation.management.service_request.dto;

import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.entity.ServiceType;

import java.time.LocalDateTime;

public record ServiceRequestSummary(
        Long id,
        ServiceType serviceType,
        ServiceRequestStatus serviceRequestStatus,
        LocalDateTime preferredDate
) {
}
