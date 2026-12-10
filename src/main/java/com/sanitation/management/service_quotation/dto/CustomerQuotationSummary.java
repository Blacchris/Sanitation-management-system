package com.sanitation.management.service_quotation.dto;

import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_request.entity.ServiceType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CustomerQuotationSummary(
        Long id,
        Long serviceRequestId,
        ServiceType serviceType,
        BigDecimal amount,
        String currency,
        ServiceQuotationStatus status,
        LocalDateTime createdAt,
        String districtName,
        String regionName
) {
}
