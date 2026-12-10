package com.sanitation.management.service_quotation.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateServiceQuotationRequestDto(@NotNull Long serviceRequestId,
                                               @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amount,
                                               @Size(max = 1000) String description) {
}
