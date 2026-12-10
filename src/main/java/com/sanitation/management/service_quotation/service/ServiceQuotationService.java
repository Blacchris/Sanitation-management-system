package com.sanitation.management.service_quotation.service;

import com.sanitation.management.admin.repository.AdministratorRepository;
import com.sanitation.management.common.exception.DuplicateResourceException;
import com.sanitation.management.common.exception.InvalidResourceStateException;
import com.sanitation.management.common.exception.ResourceNotFoundException;
import com.sanitation.management.service_quotation.dto.*;
import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_quotation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.entity.RejectedBy;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collection;

@Service
@RequiredArgsConstructor
public class ServiceQuotationService {

    private static final String CURRENCY = "GHS";

    private final ServiceRequestRepository serviceRequestRepo;
    private final ServiceQuotationRepository serviceQuotationRepo;
    private final AdministratorRepository administratorRepo;

    // =====================  Admin  =====================

    /** Sending a quotation means the organisation accepted the request: PENDING -> AWAITING_CUSTOMER_RESPONSE. */
    @Transactional
    public ServiceQuotationResponseDto createServiceQuotation(Long adminId, CreateServiceQuotationRequestDto req) {
        Long serviceRequestId = req.serviceRequestId();
        ServiceRequest serviceRequest = serviceRequestRepo.findById(serviceRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Service request", serviceRequestId));

        if (serviceQuotationRepo.existsByServiceRequestId(serviceRequestId)) {
            throw new DuplicateResourceException("A quotation already exists for this service request.");
        }
        if (serviceRequest.getServiceRequestStatus() != ServiceRequestStatus.PENDING) {
            throw new InvalidResourceStateException("A quotation can only be sent for a pending request.");
        }

        var description = req.description() == null ? null : req.description().trim();
        ServiceQuotation serviceQuotation = ServiceQuotation.builder()
                .description(description == null || description.isBlank() ? null : description)
                .amount(req.amount().setScale(2, RoundingMode.HALF_UP))
                .serviceRequest(serviceRequest)
                .build();

        // The request moves forward in the same transaction as the quotation is saved.
        serviceRequest.setServiceRequestStatus(ServiceRequestStatus.AWAITING_CUSTOMER_RESPONSE);
        serviceRequest.setAdministrator(administratorRepo.getReferenceById(adminId));
        serviceRequest.setUpdatedAt(LocalDateTime.now());

        ServiceQuotation saved = serviceQuotationRepo.save(serviceQuotation);
        return new ServiceQuotationResponseDto(
                saved.getId(),
                serviceRequest.getId(),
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

    /** Withdraws a quotation the customer hasn't answered yet; the request goes back to PENDING. */
    @Transactional
    public MessageResponseDto deleteServiceQuotation(Long serviceQuotationId) {
        ServiceQuotation quotation = findServiceQuotation(serviceQuotationId);
        assertAwaitingResponse(quotation);

        ServiceRequest request = quotation.getServiceRequest();
        if (request.getServiceRequestStatus() == ServiceRequestStatus.AWAITING_CUSTOMER_RESPONSE) {
            request.setServiceRequestStatus(ServiceRequestStatus.PENDING);
            request.setUpdatedAt(LocalDateTime.now());
        }
        serviceQuotationRepo.delete(quotation);
        return new MessageResponseDto("Service quotation deleted successfully.");
    }

    @Transactional
    public MessageResponseDto updateServiceQuotation(UpdateServiceQuotationRequest request) {
        ServiceQuotation quotation = findServiceQuotation(request.id());
        assertAwaitingResponse(quotation);
        quotation.setAmount(request.amount().setScale(2, RoundingMode.HALF_UP));
        quotation.setDescription(request.description());
        return new MessageResponseDto("Service quotation updated successfully.");
    }

    @Transactional
    public MessageResponseDto updateServiceQuotationAmount(UpdateAmountRequest request) {
        ServiceQuotation quotation = findServiceQuotation(request.id());
        assertAwaitingResponse(quotation);
        quotation.setAmount(request.amount().setScale(2, RoundingMode.HALF_UP));
        return new MessageResponseDto("Service quotation updated successfully.");
    }

    @Transactional
    public MessageResponseDto updateServiceQuotationDescription(UpdateDescriptionRequest request) {
        ServiceQuotation quotation = findServiceQuotation(request.id());
        assertAwaitingResponse(quotation);
        quotation.setDescription(request.description());
        return new MessageResponseDto("Service quotation updated successfully.");
    }

    // =====================  Customer (always the authenticated customer)  =====================

    @Transactional(readOnly = true)
    public Page<CustomerQuotationSummary> myQuotations(
            Long customerId, @Nullable Collection<ServiceQuotationStatus> statuses, Pageable pageable) {

        Page<ServiceQuotation> page = (statuses == null || statuses.isEmpty())
                ? serviceQuotationRepo.findByServiceRequest_Customer_Id(customerId, pageable)
                : serviceQuotationRepo.findByServiceRequest_Customer_IdAndStatusIn(customerId, statuses, pageable);

        return page.map(this::toSummary);
    }

    @Transactional(readOnly = true)
    public CustomerQuotationDetail myQuotation(Long customerId, Long id) {
        return toDetail(findOwned(customerId, id));
    }

    /** Accepting schedules the service: quotation ACCEPTED, request SCHEDULED, in one transaction. */
    @Transactional
    public CustomerQuotationDetail accept(Long customerId, Long id) {
        ServiceQuotation quotation = findOwned(customerId, id);
        ServiceRequest request = quotation.getServiceRequest();
        assertCanRespond(quotation, request, ServiceRequestStatus.SCHEDULED);

        var now = LocalDateTime.now();
        quotation.setStatus(ServiceQuotationStatus.ACCEPTED);
        quotation.setRespondedAt(now);
        request.setServiceRequestStatus(ServiceRequestStatus.SCHEDULED);
        request.setUpdatedAt(now);
        return toDetail(quotation);
    }

    /** Declining closes the request too: quotation REJECTED, request REJECTED (by the customer). */
    @Transactional
    public CustomerQuotationDetail reject(Long customerId, Long id, @Nullable String reason) {
        ServiceQuotation quotation = findOwned(customerId, id);
        ServiceRequest request = quotation.getServiceRequest();
        assertCanRespond(quotation, request, ServiceRequestStatus.REJECTED);

        var now = LocalDateTime.now();
        var cleaned = reason == null ? null : reason.trim();
        quotation.setStatus(ServiceQuotationStatus.REJECTED);
        quotation.setRespondedAt(now);
        request.setServiceRequestStatus(ServiceRequestStatus.REJECTED);
        request.setRejectedBy(RejectedBy.CUSTOMER);
        request.setRejectionReason(cleaned == null || cleaned.isBlank() ? null : cleaned);
        request.setDecidedAt(now);
        request.setUpdatedAt(now);
        return toDetail(quotation);
    }

    // =====================  helpers  =====================

    private ServiceQuotation findServiceQuotation(Long serviceQuotationId) {
        return serviceQuotationRepo.findById(serviceQuotationId)
                .orElseThrow(() -> new ResourceNotFoundException("Service quotation", serviceQuotationId));
    }

    // Someone else's quotation looks exactly like one that doesn't exist.
    private ServiceQuotation findOwned(Long customerId, Long id) {
        return serviceQuotationRepo.findByIdAndServiceRequest_Customer_Id(id, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Service quotation", id));
    }

    private void assertAwaitingResponse(ServiceQuotation q) {
        if (q.getStatus() != ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE) {
            throw new InvalidResourceStateException("Quotation has already been responded to.");
        }
    }

    private void assertCanRespond(ServiceQuotation q, ServiceRequest r, ServiceRequestStatus next) {
        if (q.getStatus() != ServiceQuotationStatus.AWAITING_CUSTOMER_RESPONSE) {
            throw new InvalidResourceStateException("This quotation has already been " + q.getStatus().name().toLowerCase() + ".");
        }
        if (!r.getServiceRequestStatus().canMoveTo(next)) {
            throw new InvalidResourceStateException("This request can no longer be changed.");
        }
    }

    private CustomerQuotationSummary toSummary(ServiceQuotation q) {
        var r = q.getServiceRequest();
        return new CustomerQuotationSummary(
                q.getId(), r.getId(), r.getServiceType(), q.getAmount(), CURRENCY, q.getStatus(), q.getCreatedAt(),
                r.getDistrict().getName(), r.getDistrict().getRegion().getName());
    }

    private CustomerQuotationDetail toDetail(ServiceQuotation q) {
        var r = q.getServiceRequest();
        return new CustomerQuotationDetail(
                q.getId(), r.getId(), r.getServiceType(), q.getAmount(), CURRENCY, q.getDescription(),
                q.getStatus(), q.getCreatedAt(), q.getRespondedAt(),
                r.getDescription(), r.getAddress(), r.getDistrict().getName(), r.getDistrict().getRegion().getName(),
                r.getPreferredDate(), r.getServiceRequestStatus());
    }
}
