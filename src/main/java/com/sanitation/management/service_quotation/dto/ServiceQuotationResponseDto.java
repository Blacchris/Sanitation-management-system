package com.sanitation.management.service_quotation.dto;

import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;

import java.math.BigDecimal;
public record ServiceQuotationResponseDto(
        Long id,
        Long serviceRequestId,
        String description,
        BigDecimal amount,
        ServiceQuotationStatus status
){}
