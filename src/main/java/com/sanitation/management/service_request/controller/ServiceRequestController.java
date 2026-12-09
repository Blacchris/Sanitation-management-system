package com.sanitation.management.service_request.controller;

import com.sanitation.management.service_request.dto.AdminServiceRequestResponse;
import com.sanitation.management.service_request.dto.CreateServiceRequestDto;
import com.sanitation.management.service_request.dto.CustomerServiceRequestResponse;
import com.sanitation.management.service_request.dto.ServiceRequestSummary;
import com.sanitation.management.service_request.dto.UpdateStatusDto;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.service.ServiceRequestServiceImp;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;



@NullMarked
@RestController
@RequestMapping("/api/v1/service-request")
@RequiredArgsConstructor
public class ServiceRequestController {

    private final ServiceRequestServiceImp serviceRequestServiceImp;

    @PostMapping("/create-service-request")
    public ResponseEntity<CustomerServiceRequestResponse> createServiceRequest(
            @RequestBody @Valid CreateServiceRequestDto requestDto){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(serviceRequestServiceImp.createServiceRequest(requestDto));
    }

    @GetMapping("/get-customer-request-by-id/{id}")
    public ResponseEntity<AdminServiceRequestResponse> getCustomerRequestId(@PathVariable Long id){
        return ResponseEntity.ok(serviceRequestServiceImp.getCustomerRequestById(id));
    }
    @GetMapping("/get-customer-requests")
    public ResponseEntity<Page<ServiceRequestSummary>> getAllCustomerRequest(@RequestParam ServiceRequestStatus status, Pageable pageable){
        return ResponseEntity.ok(serviceRequestServiceImp.getAllCustomerRequest(status,pageable));
    }

    @PatchMapping("/update-customer-request/{id}/{adminId}")
    public ResponseEntity<AdminServiceRequestResponse> updateCustomerRequest(
            @RequestBody @Valid UpdateStatusDto dto,
            @PathVariable Long id,
            @PathVariable Long adminId){
        return ResponseEntity.ok(serviceRequestServiceImp.updateCustomerRequest(dto,id,adminId));
    }

    @DeleteMapping("/delete-customer-request/{id}")
    public ResponseEntity<Void> deleteCustomerRequest(
            @PathVariable Long id){
        serviceRequestServiceImp.deleteCustomerRequest(id);
        return ResponseEntity.noContent().build();
    }

}
