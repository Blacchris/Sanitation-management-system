package com.sanitation.management.service_qoutation.service;

import com.sanitation.management.service_qoutation.dto.ServiceQuotationEntityDto;
import com.sanitation.management.service_qoutation.dto.ServiceQuotationRequestDto;
import com.sanitation.management.service_qoutation.dto.ServiceQuotationResponseDto;
import com.sanitation.management.service_qoutation.entity.ServiceQuotation;
import com.sanitation.management.service_qoutation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_qoutation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Builder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
@Validated
@Service
@RequiredArgsConstructor
public class ServiceQuotationService {

    private final ServiceRequestRepository serviceRequestRepo;
    private final ServiceQuotationRepository serviceQuotationRepo;

    @Transactional
    public ServiceQuotationResponseDto createServiceQuotation(@Valid ServiceQuotationRequestDto req) {
        Long serviceRequestId = req.getServiceRequestId();

        ServiceRequest serviceRequest = serviceRequestRepo.findById(serviceRequestId)
                .orElseThrow(() -> new RuntimeException("Service with Id: " + serviceRequestId + " not found"));

        if (serviceQuotationRepo.existsByServiceRequestId(serviceRequestId)) {
            throw new RuntimeException("A quotation already exists for this service request.");
        }

        ServiceQuotation serviceQuotation = ServiceQuotation.builder()
                .description(req.getDescription())
                .amount(req.getAmount())
                .serviceRequest(serviceRequest)
                .build();
        serviceQuotationRepo.save(serviceQuotation);

        return new ServiceQuotationResponseDto("Service Quotation is created successfully");
    }

@Transactional
public ServiceQuotationEntityDto getServiceQuotation(@NotNull Long serviceQuotationId){
        //Todo: create custom exception for this
    ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

    return new ServiceQuotationEntityDto(quotation);
}

@Transactional
public ServiceQuotationResponseDto deleteServiceQuotation(@NotNull Long serviceQuotationId){
    //Todo: create custom exception for this

    ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

    if(quotation.getStatus().equals(ServiceQuotationStatus.ACCEPTED)){
        throw new RuntimeException("Cannot change accepted service quotation.");
    }
        serviceQuotationRepo.deleteById(serviceQuotationId);
        return new ServiceQuotationResponseDto("Service quotation deleted successfully.");
}


    @Transactional
    public ServiceQuotationResponseDto updateServiceQuotation(@NotNull Long serviceQuotationId , @Valid ServiceQuotationRequestDto newServiceQuotation){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

        if(!quotation.getStatus().equals(ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE)){
            throw new RuntimeException("Cannot change accepted service quotation.");
        }
        quotation.setAmount(newServiceQuotation.getAmount());
        quotation.setDescription(newServiceQuotation.getDescription());
//
        serviceQuotationRepo.save(quotation);

        return new ServiceQuotationResponseDto("Service quotation updated successfully.");
    }

    @Transactional
    public ServiceQuotationResponseDto updateServiceQuotationAmount(
            @NotNull Long serviceQuotationId ,
            @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount
    ){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

        if(!quotation.getStatus().equals(ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE)){
            throw new RuntimeException("Cannot change accepted service quotation.");
        }
        quotation.setAmount(amount);
        serviceQuotationRepo.save(quotation);
        return new ServiceQuotationResponseDto("Service quotation updated successfully.");
    }


    @Transactional
    public ServiceQuotationResponseDto updateServiceQuotationDescription(@NotNull Long serviceQuotationId , @NotNull String description){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

        if(!quotation.getStatus().equals(ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE)){
            throw new RuntimeException("Cannot change accepted service quotation.");
        }
        quotation.setDescription(description);
        serviceQuotationRepo.save(quotation);
        return new ServiceQuotationResponseDto("Service quotation updated successfully.");
    }


    @Transactional
    public ServiceQuotationResponseDto updateServiceQuotationStatus(Long serviceQuotationId ,@Valid ServiceQuotationStatus status){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

        if (quotation.getStatus() != ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE) {
            throw new RuntimeException("Quotation has already been responded to.");
        }
        if (status == ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE) {
            throw new RuntimeException("Status must be ACCEPTED or REJECTED.");
        }

        quotation.setStatus(status);
        serviceQuotationRepo.save(quotation);
        return new ServiceQuotationResponseDto("Service quotation updated successfully.");
    }


    private ServiceQuotation findServiceQuotation(@NotNull Long serviceQuotationId){
        return serviceQuotationRepo.findById(serviceQuotationId)
                .orElseThrow(()->new RuntimeException("Service request with id "+ serviceQuotationId +" not found."));

    }

}
