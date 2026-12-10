package com.sanitation.management.service_quotation.dto;

import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.entity.ServiceType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CustomerQuotationDetail(
        Long id,
        Long serviceRequestId,
        ServiceType serviceType,
        BigDecimal amount,
        String currency,
        String quotationDescription,
        ServiceQuotationStatus status,
        LocalDateTime createdAt,
        LocalDateTime respondedAt,
        String requestDescription,
        String address,
        String districtName,
        String regionName,
        LocalDateTime preferredDate,
        ServiceRequestStatus requestStatus
) {
}
