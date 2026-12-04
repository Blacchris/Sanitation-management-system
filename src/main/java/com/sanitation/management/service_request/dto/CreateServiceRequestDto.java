package com.sanitation.management.service_request.dto;

import com.sanitation.management.service_request.entity.ServiceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreateServiceRequestDto(

        @NotBlank
        Long customerId,

         @NotNull(message = "service type needed")
         ServiceType serviceType,

         @Size(max = 50 , message = "not more than 50")
         String description,

        @NotBlank(message = "district cannot be blank")
        @NotNull(message="district required")
        Long districtId,

        @NotBlank(message = "address cannot be blank")
        @NotNull(message = "address required")
        String address,

        @NotBlank(message="cannot be blank")
        LocalDateTime preferredDate

        ) {
}
