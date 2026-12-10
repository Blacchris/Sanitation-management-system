package com.sanitation.management.service_quotation.dto;


import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_request.entity.ServiceRequest;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class ServiceQuotationDetailResponseDto {
    private Long id;

    private Long customerId;

    private Long serviceRequestId;

    private BigDecimal amount;

    private String description;

    private ServiceQuotationStatus status;


    public ServiceQuotationDetailResponseDto(ServiceQuotation quotation) {
        ServiceRequest serviceRequest = quotation.getServiceRequest();
        this.id = quotation.getId();
        this.customerId = serviceRequest.getCustomer().getId();
        this.serviceRequestId = quotation.getServiceRequest().getId();
        this.amount = quotation.getAmount();
        this.description = quotation.getDescription();
        this.status = quotation.getStatus();

    }
}
