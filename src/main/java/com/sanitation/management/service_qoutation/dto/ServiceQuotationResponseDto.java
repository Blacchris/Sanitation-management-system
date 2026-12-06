package com.sanitation.management.service_qoutation.dto;

import com.sanitation.management.service_qoutation.entity.ServiceQuotation;
import com.sanitation.management.service_qoutation.entity.ServiceQuotationStatus;

import java.math.BigDecimal;
public record ServiceQuotationResponseDto(
        Long id,
        Long serviceRequestId,
        String description,
        BigDecimal amount,
        ServiceQuotationStatus status
){}
