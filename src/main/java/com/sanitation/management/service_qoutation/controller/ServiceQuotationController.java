package com.sanitation.management.service_qoutation.controller;

import com.sanitation.management.service_qoutation.dto.ServiceQuotationEntityDto;
import com.sanitation.management.service_qoutation.dto.ServiceQuotationRequestDto;
import com.sanitation.management.service_qoutation.dto.ServiceQuotationResponseDto;
import com.sanitation.management.service_qoutation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_qoutation.service.ServiceQuotationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/quotations/")//Todo: Add url
@RequiredArgsConstructor
public class ServiceQuotationController {
    private final ServiceQuotationService serviceQuotationService;

    @PostMapping("/create")
    public ServiceQuotationResponseDto createServiceQuotation(@RequestBody @Valid ServiceQuotationRequestDto request){
         return serviceQuotationService.createServiceQuotation(request);
    }


    @GetMapping("/get/{serviceQuotationId}")
    public ServiceQuotationEntityDto getServiceQuotation(@PathVariable @NotNull Long serviceQuotationId){
         return serviceQuotationService.getServiceQuotation(serviceQuotationId);
    }

    @DeleteMapping("/delete/{serviceQuotationId}")
    public ServiceQuotationResponseDto deleteServiceQuotation(@PathVariable @NotNull Long serviceQuotationId){
         return serviceQuotationService.deleteServiceQuotation(serviceQuotationId);
    }

    @PutMapping("/update/{serviceQuotationId}")
    public ServiceQuotationResponseDto updateServiceQuotation(@PathVariable @NotNull Long serviceQuotationId ,@RequestBody @Valid ServiceQuotationRequestDto request){
         return serviceQuotationService.updateServiceQuotation(serviceQuotationId ,request);
    }

    @PutMapping("/update/amount/{serviceQuotationId}/{amount}")
    public ServiceQuotationResponseDto updateServiceQuotationAmount(
            @PathVariable @NotNull Long serviceQuotationId ,
            @PathVariable @Positive @Digits(integer = 10,fraction = 2) BigDecimal amount){
         return serviceQuotationService.updateServiceQuotationAmount(serviceQuotationId ,amount);
    }

    @PutMapping("/update/description/{serviceQuotationId}/{description}")
    public ServiceQuotationResponseDto updateServiceQuotationDescription(@PathVariable @NotNull Long serviceQuotationId ,@PathVariable String description){
         return serviceQuotationService.updateServiceQuotationDescription(serviceQuotationId ,description);
    }

    @PutMapping("/update/status/{serviceQuotationId}/{status}")
    public ServiceQuotationResponseDto updateServiceQuotationStatus(@PathVariable @NotNull Long serviceQuotationId ,@PathVariable @Valid ServiceQuotationStatus status){

         return serviceQuotationService.updateServiceQuotationStatus(serviceQuotationId ,status);
    }
}
