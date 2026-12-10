package com.sanitation.management.service_quotation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateDescriptionRequest(@NotNull Long id,@NotBlank String description) {
}
