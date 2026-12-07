package com.sanitation.management.service_quotation.service;

import com.sanitation.management.common.exception.DuplicateResourceException;
import com.sanitation.management.common.exception.InvalidRequestException;
import com.sanitation.management.common.exception.InvalidResourceStateException;
import com.sanitation.management.common.exception.ResourceNotFoundException;
import com.sanitation.management.service_quotation.dto.*;
import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_quotation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ServiceQuotationService {

    private final ServiceRequestRepository serviceRequestRepo;
    private final ServiceQuotationRepository serviceQuotationRepo;

    @Transactional
    public ServiceQuotationResponseDto createServiceQuotation(CreateServiceQuotationRequestDto req) {
        Long serviceRequestId = req.serviceRequestId();

        ServiceRequest serviceRequest = serviceRequestRepo.findById(serviceRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Service request", req.serviceRequestId()));

        if (serviceQuotationRepo.existsByServiceRequestId(serviceRequestId)) {
            throw new DuplicateResourceException("A quotation already exists for this service request.");
        }

        ServiceQuotation serviceQuotation = ServiceQuotation.builder()
                .description(req.description())
                .amount(req.amount())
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
        throw new InvalidResourceStateException("Cannot delete accepted service quotation.");
    }
        serviceQuotationRepo.deleteById(quotation.getId());
        serviceQuotationRepo.delete(quotation);
        return new MessageResponseDto("Service quotation deleted successfully.");
}


    @Transactional
    public MessageResponseDto updateServiceQuotation(UpdateServiceQuotationRequest request){
        ServiceQuotation quotation = findServiceQuotation(request.id());

        assertAwaitingResponse(quotation);
        quotation.setAmount(request.amount());
        quotation.setDescription(request.description());

        //@Transactional takes care of this
        //serviceQuotationRepo.save(quotation);

        return new MessageResponseDto("Service quotation updated successfully.");
    }

    @Transactional
    public MessageResponseDto updateServiceQuotationAmount(UpdateAmountRequest serviceQuotation){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotation.id());

        assertAwaitingResponse(quotation);
        quotation.setAmount(serviceQuotation.amount());

        //@Transactional takes care of this
        //serviceQuotationRepo.save(quotation);
        return new MessageResponseDto("Service quotation updated successfully.");
    }


    @Transactional
    public MessageResponseDto updateServiceQuotationDescription(UpdateDescriptionRequest serviceQuotation){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotation.id());

        assertAwaitingResponse(quotation);
        quotation.setDescription(serviceQuotation.description());

         //@Transactional takes care of this
        //serviceQuotationRepo.save(quotation);

        return new MessageResponseDto("Service quotation updated successfully.");
    }


    @Transactional
    public MessageResponseDto updateServiceQuotationStatus(UpdateStatusRequest serviceQuotation){
        ServiceQuotation quotation = findServiceQuotation(serviceQuotation.id());

        assertAwaitingResponse(quotation);
        if (serviceQuotation.status() == ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE) {
            throw new InvalidResourceStateException("Status must be ACCEPTED or REJECTED.");
        }

        quotation.setStatus(serviceQuotation.status());

        //@Transactional takes care of this
        //serviceQuotationRepo.save(quotation);
        return new MessageResponseDto("Service quotation updated successfully.");
    }


    private ServiceQuotation findServiceQuotation(Long serviceQuotationId){
        return serviceQuotationRepo.findById(serviceQuotationId)
                .orElseThrow(()->new ResourceNotFoundException("Service quotation", serviceQuotationId));

    }

    private void assertAwaitingResponse(ServiceQuotation q) {
        if (q.getStatus() != ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE) {
            throw new InvalidResourceStateException("Quotation has already been responded to.");
        }
    }

}
