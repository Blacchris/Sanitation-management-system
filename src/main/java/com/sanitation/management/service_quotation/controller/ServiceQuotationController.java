package com.sanitation.management.service_quotation.controller;

import com.sanitation.management.common.exception.InvalidRequestException;
import com.sanitation.management.security.AuthenticatedAccount;
import com.sanitation.management.service_quotation.dto.*;
import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_quotation.service.ServiceQuotationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/quotations")
@RequiredArgsConstructor
public class ServiceQuotationController {

    private static final Set<String> SORTABLE = Set.of("createdAt", "amount", "status", "id");
    private static final int MAX_PAGE_SIZE = 50;

    private final ServiceQuotationService serviceQuotationService;

    // ===================== Admin =====================

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ServiceQuotationResponseDto> createServiceQuotation(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @Valid @RequestBody CreateServiceQuotationRequestDto request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(serviceQuotationService.createServiceQuotation(account.id(), request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ServiceQuotationDetailResponseDto getServiceQuotation(@PathVariable Long id) {
        return serviceQuotationService.getServiceQuotation(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MessageResponseDto deleteServiceQuotation(@PathVariable Long id) {
        return serviceQuotationService.deleteServiceQuotation(id);
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public MessageResponseDto updateServiceQuotation(@Valid @RequestBody UpdateServiceQuotationRequest serviceQuotation) {
        return serviceQuotationService.updateServiceQuotation(serviceQuotation);
    }

    @PatchMapping("/amount")
    @PreAuthorize("hasRole('ADMIN')")
    public MessageResponseDto updateServiceQuotationAmount(@Valid @RequestBody UpdateAmountRequest serviceQuotation) {
        return serviceQuotationService.updateServiceQuotationAmount(serviceQuotation);
    }

    @PatchMapping("/description")
    @PreAuthorize("hasRole('ADMIN')")
    public MessageResponseDto updateServiceQuotationDescription(@Valid @RequestBody UpdateDescriptionRequest serviceQuotation) {
        return serviceQuotationService.updateServiceQuotationDescription(serviceQuotation);
    }

    // ===================== Customer (always scoped to the authenticated customer) =====================

    // ?statuses=AWAITING_CUSTOMER_RESPONSE   or   ?statuses=ACCEPTED,REJECTED
    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Page<CustomerQuotationSummary>> myQuotations(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @RequestParam(required = false) @Nullable List<ServiceQuotationStatus> statuses,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        pageable.getSort().forEach(order -> {
            if (!SORTABLE.contains(order.getProperty())) {
                throw new InvalidRequestException("unsupported sort property");
            }
        });
        Pageable safe = PageRequest.of(
                pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE), pageable.getSort());

        return ResponseEntity.ok(serviceQuotationService.myQuotations(account.id(), statuses, safe));
    }

    @GetMapping("/my/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerQuotationDetail> myQuotation(
            @AuthenticationPrincipal AuthenticatedAccount account, @PathVariable Long id) {

        return ResponseEntity.ok(serviceQuotationService.myQuotation(account.id(), id));
    }

    @PostMapping("/my/{id}/accept")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerQuotationDetail> accept(
            @AuthenticationPrincipal AuthenticatedAccount account, @PathVariable Long id) {

        return ResponseEntity.ok(serviceQuotationService.accept(account.id(), id));
    }

    @PostMapping("/my/{id}/reject")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerQuotationDetail> reject(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) @Nullable RejectQuotationRequest body) {

        return ResponseEntity.ok(serviceQuotationService.reject(account.id(), id, body == null ? null : body.reason()));
    }
}
