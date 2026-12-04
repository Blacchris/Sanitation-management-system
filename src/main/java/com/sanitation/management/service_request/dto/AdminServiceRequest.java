package com.sanitation.management.service_request.dto;

import com.sanitation.management.admin.entity.Administrator;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;



public record AdminServiceRequest(
        ServiceRequestStatus serviceRequestStatus,

        Long administratorId,

        String rejectionReason




) {
}
