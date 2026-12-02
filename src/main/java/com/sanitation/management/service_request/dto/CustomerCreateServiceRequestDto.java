package com.sanitation.management.service_request.dto;

import com.sanitation.management.service_request.entity.ServiceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerCreateServiceRequestDto(
        //todo: finish the create service request dto fields
         ServiceType serviceType,

         @NotBlank(message = "description cannot be blank")
         @Size(max = 50 , message = "not more than 50")
         String description
        ) {
}
