package com.sanitation.management.service_request.controller;

import com.sanitation.management.security.AuthenticatedAccount;
import com.sanitation.management.service_request.dto.AdminServiceRequestResponse;
import com.sanitation.management.service_request.dto.CreateServiceRequestDto;
import com.sanitation.management.service_request.dto.CustomerServiceRequestResponse;
import com.sanitation.management.service_request.dto.DistrictResponseDto;
import com.sanitation.management.service_request.dto.RegionOptionDto;
import com.sanitation.management.service_request.dto.ServiceRequestSummary;
import com.sanitation.management.service_request.dto.UpdateStatusDto;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.service.ServiceRequestService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import com.sanitation.management.common.exception.InvalidServiceRequestException;
import com.sanitation.management.service_request.dto.CustomerRequestDetail;
import com.sanitation.management.service_request.dto.CustomerRequestSummary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import java.util.Set;

@NullMarked
@RestController
@RequestMapping("/api/v1/service-request")
@RequiredArgsConstructor
public class ServiceRequestController {

    private final ServiceRequestService serviceRequestService;

    // Customer creates a request; customer identity comes from the login
    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerServiceRequestResponse> createServiceRequest(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @RequestBody @Valid CreateServiceRequestDto requestDto) {

        Long customerId = account.id();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(serviceRequestService.createServiceRequest(customerId, requestDto));
    }

    private static final Set<String> SORTABLE = Set.of("createdAt", "preferredDate", "serviceRequestStatus", "id");
    private static final int MAX_PAGE_SIZE = 50;

    // Customer lists only their own requests, optionally filtered by one or more statuses:
    //   ?statuses=PENDING   or   ?statuses=READY_FOR_SCHEDULING,SCHEDULED,IN_PROGRESS
    // An unknown status value is rejected with 400 by Spring's enum conversion.
    @GetMapping("/my-requests")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Page<CustomerRequestSummary>> getMyRequests(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @RequestParam(required = false) @Nullable List<ServiceRequestStatus> statuses,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        pageable.getSort().forEach(order -> {
            if (!SORTABLE.contains(order.getProperty())) {
                throw new InvalidServiceRequestException("unsupported sort property");
            }
        });
        Pageable safe = PageRequest.of(
                pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE), pageable.getSort());

        Long customerId = account.id();
        return ResponseEntity.ok(
                serviceRequestService.getMyRequests(customerId, statuses, safe)
        );
    }

    // Customer views one of their own requests (404 if it isn't theirs)
    @GetMapping("/my-requests/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerRequestDetail> getMyRequestById(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @PathVariable Long id) {

        Long customerId = account.id();
        return ResponseEntity.ok(
                serviceRequestService.getMyRequestById(customerId, id)
        );
    }

    @GetMapping("/customer-request/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminServiceRequestResponse> getCustomerRequestId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                serviceRequestService.getCustomerRequestById(id)
        );
    }

    @GetMapping("/customer-request")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<ServiceRequestSummary>> getAllCustomerRequest(
            @RequestParam ServiceRequestStatus status,
            Pageable pageable) {

        return ResponseEntity.ok(
                serviceRequestService.getAllCustomerRequest(status, pageable)
        );
    }

    // {adminId} removed from the path; the admin is whoever is logged in
    @PatchMapping("/customer-request/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminServiceRequestResponse> updateCustomerRequest(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @RequestBody @Valid UpdateStatusDto dto,
            @PathVariable Long id) {

        Long adminId = account.id();
        return ResponseEntity.ok(
                serviceRequestService.updateCustomerRequest(dto, id, adminId)
        );
    }

    @DeleteMapping("/customer-request/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCustomerRequest(
            @PathVariable Long id) {

        serviceRequestService.deleteCustomerRequest(id);

        return ResponseEntity.noContent().build();
    }

    // Retrieve all Ghana regions
    @GetMapping("/regions")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<List<RegionOptionDto>> getAllRegions() {

        return ResponseEntity.ok(
                serviceRequestService.getAllRegions()
        );
    }

    // Retrieve districts belonging to a selected region
    @GetMapping("/regions/{regionId}/districts")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<List<DistrictResponseDto>> getDistrictsByRegionId(
            @PathVariable Long regionId) {

        return ResponseEntity.ok(
                serviceRequestService.getDistrictsByRegionId(regionId)
        );
    }
}