package com.sanitation.management.service_qoutation.service;

import com.sanitation.management.common.exception.DuplicateResourceException;
import com.sanitation.management.common.exception.InvalidRequestException;
import com.sanitation.management.common.exception.InvalidResourceStateException;
import com.sanitation.management.common.exception.ResourceNotFoundException;
import com.sanitation.management.service_qoutation.dto.*;
import com.sanitation.management.service_qoutation.entity.ServiceQuotation;
import com.sanitation.management.service_qoutation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_qoutation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
@Service
@RequiredArgsConstructor
public class ServiceQuotationService {

    private final ServiceRequestRepository serviceRequestRepo;
    private final ServiceQuotationRepository serviceQuotationRepo;

    @Transactional
    public ServiceQuotationResponseDto createServiceQuotation(ServiceQuotationRequestDto req) {
        Long serviceRequestId = req.getServiceRequestId();

        ServiceRequest serviceRequest = serviceRequestRepo.findById(serviceRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Service request", req.getServiceRequestId()));

        if (serviceQuotationRepo.existsByServiceRequestId(serviceRequestId)) {
            throw new DuplicateResourceException("A quotation already exists for this service request.");
        }

        ServiceQuotation serviceQuotation = ServiceQuotation.builder()
                .description(req.getDescription())
                .amount(req.getAmount())
                .serviceRequest(serviceRequest)
                .build();
        ServiceQuotation saved = serviceQuotationRepo.save(serviceQuotation);

        return new ServiceQuotationResponseDto(
                saved.getId(),
                saved.getServiceRequest().getId(),
                saved.getDescription(),
                saved.getAmount(),
                saved.getStatus()
                );
    }

    @Transactional(readOnly = true)
    public ServiceQuotationDetailResponseDto getServiceQuotation(Long serviceQuotationId) {
        ServiceQuotation quotation = serviceQuotationRepo.findByIdWithDetails(serviceQuotationId)
                .orElseThrow(() -> new ResourceNotFoundException("Service quotation", serviceQuotationId));

        return new ServiceQuotationDetailResponseDto(quotation);
    }

@Transactional
public MessageResponseDto deleteServiceQuotation(Long serviceQuotationId){

    ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

    if(quotation.getStatus().equals(ServiceQuotationStatus.ACCEPTED)){
        throw new InvalidResourceStateException("Cannot change accepted service quotation.");
    }
        serviceQuotationRepo.deleteById(serviceQuotationId);
        return new MessageResponseDto("Service quotation deleted successfully.");
}


    @Transactional
    public MessageResponseDto updateServiceQuotation(Long serviceQuotationId ,ServiceQuotationRequestDto newServiceQuotation){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

        if(!quotation.getStatus().equals(ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE)){
            throw new InvalidRequestException("Cannot change accepted service quotation.");
        }
        quotation.setAmount(newServiceQuotation.getAmount());
        quotation.setDescription(newServiceQuotation.getDescription());

        //@Transactional takes care of this
        //serviceQuotationRepo.save(quotation);

        return new MessageResponseDto("Service quotation updated successfully.");
    }

    @Transactional
    public MessageResponseDto updateServiceQuotationAmount(
            Long serviceQuotationId ,BigDecimal amount
    ){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

        if(!quotation.getStatus().equals(ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE)){
            throw new InvalidRequestException("Cannot change accepted service quotation.");
        }
        quotation.setAmount(amount);

        //@Transactional takes care of this
        //serviceQuotationRepo.save(quotation);
        return new MessageResponseDto("Service quotation updated successfully.");
    }


    @Transactional
    public MessageResponseDto updateServiceQuotationDescription(Long serviceQuotationId , String description){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

        if(!quotation.getStatus().equals(ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE)){
            throw new InvalidRequestException("Quotation has already been responded to.");
        }
        quotation.setDescription(description);

         //@Transactional takes care of this
        //serviceQuotationRepo.save(quotation);

        return new MessageResponseDto("Service quotation updated successfully.");
    }


    @Transactional
    public MessageResponseDto updateServiceQuotationStatus(Long serviceQuotationId ,ServiceQuotationStatus status){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);

        if (quotation.getStatus() != ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE) {
            throw new InvalidRequestException("Quotation has already been responded to.");
        }
        if (status == ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE) {
            throw new InvalidRequestException("Status must be ACCEPTED or REJECTED.");
        }

        quotation.setStatus(status);

        //@Transactional takes care of this
        //serviceQuotationRepo.save(quotation);
        return new MessageResponseDto("Service quotation updated successfully.");
    }


    private ServiceQuotation findServiceQuotation(Long serviceQuotationId){
        return serviceQuotationRepo.findById(serviceQuotationId)
                .orElseThrow(()->new ResourceNotFoundException("Service quotation", serviceQuotationId));

    }

}
