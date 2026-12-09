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

    // Customer lists only their own requests, optionally filtered by status
    @GetMapping("/my-requests")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Page<ServiceRequestSummary>> getMyRequests(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @RequestParam(required = false) @Nullable ServiceRequestStatus status,
            Pageable pageable) {

        Long customerId = account.id();
        return ResponseEntity.ok(
                serviceRequestService.getMyRequests(customerId, status, pageable)
        );
    }

    // Customer views one of their own requests (404 if it isn't theirs)
    @GetMapping("/my-requests/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerServiceRequestResponse> getMyRequestById(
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