package com.sanitation.management.service_quotation.controller;

import com.sanitation.management.service_quotation.dto.*;
import com.sanitation.management.service_quotation.service.ServiceQuotationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/quotations")
@RequiredArgsConstructor
public class ServiceQuotationController {
    private final ServiceQuotationService serviceQuotationService;

    @PostMapping()
    public ResponseEntity<ServiceQuotationResponseDto> createServiceQuotation(
            @Valid @RequestBody CreateServiceQuotationRequestDto request
    ){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(serviceQuotationService.createServiceQuotation(request));
    }


    @GetMapping("/{id}")
    public ServiceQuotationDetailResponseDto getServiceQuotation(@PathVariable Long id) {
        return serviceQuotationService.getServiceQuotation(id);
    }

    @DeleteMapping("/{id}")
    public MessageResponseDto deleteServiceQuotation(@PathVariable Long id) {
        return serviceQuotationService.deleteServiceQuotation(id);
    }

    @PutMapping()
    public MessageResponseDto updateServiceQuotation(@Valid @RequestBody UpdateServiceQuotationRequest serviceQuotation){
         return serviceQuotationService.updateServiceQuotation(serviceQuotation);
    }

    @PatchMapping("/amount")
    public MessageResponseDto updateServiceQuotationAmount(@Valid @RequestBody UpdateAmountRequest serviceQuotation){
         return serviceQuotationService.updateServiceQuotationAmount(serviceQuotation);
    }

    @PatchMapping("/description")
    public MessageResponseDto updateServiceQuotationDescription(@Valid @RequestBody UpdateDescriptionRequest serviceQuotation){
         return serviceQuotationService.updateServiceQuotationDescription(serviceQuotation);
    }

    @PatchMapping("/status")
    public MessageResponseDto updateServiceQuotationStatus(@Valid @RequestBody UpdateStatusRequest serviceQuotation){

         return serviceQuotationService.updateServiceQuotationStatus(serviceQuotation);
    }
}
