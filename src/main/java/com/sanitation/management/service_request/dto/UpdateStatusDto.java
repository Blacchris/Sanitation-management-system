package com.sanitation.management.service_request.dto;


import com.sanitation.management.service_request.entity.ServiceRequestStatus;



public record UpdateStatusDto(
        ServiceRequestStatus serviceRequestStatus,


        String rejectionReason




) {
}
