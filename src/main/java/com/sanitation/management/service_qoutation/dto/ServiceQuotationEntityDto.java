package com.sanitation.management.service_qoutation.dto;


import com.sanitation.management.service_qoutation.entity.ServiceQuotation;
import com.sanitation.management.service_qoutation.entity.ServiceQuotationStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class ServiceQuotationEntityDto {
    private Long id;

    private Long serviceRequestId;

    private BigDecimal amount;

    private String description;

    private String status;


    public ServiceQuotationEntityDto(ServiceQuotation quotation) {
        this.id = quotation.getId();
        this.serviceRequestId = quotation.getServiceRequest().getId();
        this.amount = quotation.getAmount();
        this.description = quotation.getDescription();
        this.status = quotation.getStatus().toString();

    }
}
