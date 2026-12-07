package com.sanitation.management.service_request.dto;

import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.entity.ServiceType;

import java.time.LocalDateTime;

public record CustomerServiceRequestResponse(

        String message,
        ServiceType serviceType,
        DistrictResponseDto response,
        String address,
        LocalDateTime preferredDate,
        ServiceRequestStatus requestStatus

) {
}
