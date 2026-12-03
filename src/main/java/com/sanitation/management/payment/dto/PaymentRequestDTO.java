package com.sanitation.management.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Setter
@Getter
@NoArgsConstructor
public class PaymentRequestDTO {

    @NotNull
    private Long serviceRequestId;

    @NotNull
    private Long serviceQuotationId;

}
