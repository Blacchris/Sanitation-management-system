package com.sanitation.management.service_request.dto;


import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.entity.ServiceType;


import java.time.LocalDateTime;

public record AdminServiceRequestResponse(

        Long id,

        CustomerResponse customerInfo,

        ServiceType serviceType,

        String description,

        DistrictResponseDto districtInfo,

        String address,

        LocalDateTime preferredDate,

        ServiceRequestStatus serviceRequestStatus,

        AdminResponse decidedByAdmin,

        LocalDateTime decidedAt,

        String rejectionReason,

        LocalDateTime completedAt,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {
}
