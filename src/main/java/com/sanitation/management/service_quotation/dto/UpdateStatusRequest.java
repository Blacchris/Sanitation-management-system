package com.sanitation.management.service_quotation.dto;

import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
        @NotNull Long id,
        @NotNull ServiceQuotationStatus status) {
}
