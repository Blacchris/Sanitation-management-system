package com.sanitation.management.service_quotation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateDescriptionRequest(@NotNull Long id,@NotBlank @Size(max = 1000) String description) {
}
